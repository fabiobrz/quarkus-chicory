/*
* Licensed to the Apache Software Foundation (ASF) under one or more
* contributor license agreements.  See the NOTICE file distributed with
* this work for additional information regarding copyright ownership.
* The ASF licenses this file to You under the Apache License, Version 2.0
* (the "License"); you may not use this file except in compliance with
* the License.  You may obtain a copy of the License at
*
*      http://www.apache.org/licenses/LICENSE-2.0
*
* Unless required by applicable law or agreed to in writing, software
* distributed under the License is distributed on an "AS IS" BASIS,
* WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
* See the License for the specific language governing permissions and
* limitations under the License.
*/
package io.quarkiverse.chicory.it;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import com.dylibso.chicory.runtime.ExportFunction;
import com.dylibso.chicory.runtime.Instance;
import com.dylibso.chicory.runtime.Store;
import com.dylibso.chicory.wasi.WasiOptions;
import com.dylibso.chicory.wasi.WasiPreview1;
import com.dylibso.chicory.wasm.WasmModule;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import io.quarkiverse.chicory.runtime.wasm.WasmQuarkusContext;

/**
 * LangChain4j ChatLanguageModel implementation backed by Chicory WASM runtime.
 *
 * This demonstrates the integration pattern between:
 * - Quarkus Chicory (WASM runtime)
 * - Quarkus LangChain4j (AI orchestration)
 * - llama2.c WASM (LLM inference)
 *
 * Key features:
 * - Implements LangChain4j's ChatLanguageModel interface
 * - Converts LangChain4j messages to llama2.c prompts
 * - Runs inference via WASM with WASI support
 * - Provides structured AI responses
 */
@ApplicationScoped
public class ChicoryLlamaModel implements ChatModel {

    @Inject
    @Named("llama2c")
    WasmQuarkusContext wasmQuarkusContext;

    // Configuration for inference
    private static final int DEFAULT_STEPS = 10; // CI-friendly default
    private static final double DEFAULT_TEMPERATURE = 0.8;

    /**
     * Generate a response from a chat request.
     *
     * This is the main LangChain4j integration point.
     */
    @Override
    public ChatResponse doChat(ChatRequest chatRequest) {
        try {
            // Convert LangChain4j messages to a single prompt
            String prompt = convertMessagesToPrompt(chatRequest.messages());

            // Run inference via WASM
            String generatedText = runInference(prompt, DEFAULT_STEPS, DEFAULT_TEMPERATURE);

            // Return as LangChain4j ChatResponse
            return ChatResponse.builder()
                    .aiMessage(new AiMessage(generatedText))
                    .build();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate response via Chicory WASM", e);
        }
    }

    /**
     * Convert LangChain4j chat messages to a prompt string.
     *
     * Handles:
     * - SystemMessage: Prepended as context
     * - UserMessage: The actual user input
     * - AiMessage: Previous AI responses (for conversation history)
     */
    private String convertMessagesToPrompt(List<ChatMessage> messages) {
        StringBuilder promptBuilder = new StringBuilder();

        for (ChatMessage message : messages) {
            if (message instanceof SystemMessage) {
                SystemMessage systemMessage = (SystemMessage) message;
                promptBuilder.append("[SYSTEM] ").append(systemMessage.text()).append("\n");
            } else if (message instanceof UserMessage) {
                UserMessage userMessage = (UserMessage) message;
                promptBuilder.append(userMessage.singleText());
            } else if (message instanceof AiMessage) {
                AiMessage aiMessage = (AiMessage) message;
                promptBuilder.append("[AI] ").append(aiMessage.text()).append("\n");
            }
        }

        return promptBuilder.toString().trim();
    }

    /**
     * Run inference with the llama2.c WASM module.
     *
     * This is the core integration with Chicory WASM runtime.
     */
    private String runInference(String prompt, int steps, double temperature) throws IOException {
        WasmModule wasmModule = wasmQuarkusContext.getWasmModule();
        if (wasmModule == null) {
            throw new IllegalStateException("WASM module not found!");
        }

        // Capture stdout and stderr
        ByteArrayOutputStream stdout = new ByteArrayOutputStream();
        ByteArrayOutputStream stderr = new ByteArrayOutputStream();

        // Get the path to the wasm resources directory from classpath
        java.net.URL resourceUrl = getClass().getClassLoader().getResource("wasm/stories15M.bin");
        if (resourceUrl == null) {
            throw new IllegalStateException("Model file not found in classpath: wasm/stories15M.bin");
        }

        Path resourcesPath;
        try {
            if (resourceUrl.getProtocol().equals("file")) {
                resourcesPath = Paths.get(resourceUrl.toURI()).getParent();
            } else {
                throw new IllegalStateException("Model must be accessible as a file, not from JAR");
            }
        } catch (java.net.URISyntaxException e) {
            throw new IOException("Failed to resolve resource path", e);
        }

        // Build command-line arguments for llama2.c
        List<String> args = java.util.Arrays.asList(
                "llama2c.wasm",
                "stories15M.bin",
                "-t", String.valueOf(temperature),
                "-n", String.valueOf(steps),
                "-i", prompt);

        // Create WASI options with preopened directory
        WasiOptions options = WasiOptions.builder()
                .withStdout(stdout)
                .withStderr(stderr)
                .withArguments(args)
                .withDirectory(".", resourcesPath)
                .build();

        WasiPreview1 wasi = WasiPreview1.builder()
                .withOptions(options)
                .build();

        Store store = new Store().addFunction(wasi.toHostFunctions());

        // Create instance with WASI support
        Instance instance = Instance.builder(wasmModule)
                .withMachineFactory(wasmQuarkusContext.getMachineFactory())
                .withImportValues(store.toImportValues())
                .withStart(false)
                .build();

        // Run the WASM module
        try {
            ExportFunction start = instance.export("_start");
            start.apply();
        } catch (com.dylibso.chicory.wasi.WasiExitException e) {
            if (e.exitCode() != 0) {
                String errorOutput = stderr.toString();
                throw new RuntimeException("Inference failed with exit code " + e.exitCode() +
                        (errorOutput.isEmpty() ? "" : ": " + errorOutput));
            }
        }

        // Return the generated text from stdout
        String output = stdout.toString();
        if (output.isEmpty()) {
            String errorOutput = stderr.toString();
            throw new RuntimeException("No output generated" +
                    (errorOutput.isEmpty() ? "" : ": " + errorOutput));
        }

        return output;
    }
}
