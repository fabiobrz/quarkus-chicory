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

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;

import com.dylibso.chicory.runtime.ExportFunction;
import com.dylibso.chicory.runtime.Instance;
import com.dylibso.chicory.runtime.Store;
import com.dylibso.chicory.wasi.WasiOptions;
import com.dylibso.chicory.wasi.WasiPreview1;
import com.dylibso.chicory.wasm.WasmModule;

import io.quarkiverse.chicory.runtime.wasm.WasmQuarkusContext;

/**
 * REST Resource demonstrating Quarkus Chicory + WASM-based LLM inference.
 *
 * This integration test shows how to:
 * 1. Use Quarkus Chicory to run WASI-compatible WASM modules
 * 2. Provide file system access via WASI preopened directories
 * 3. Pass command-line arguments to WASM modules
 * 4. Capture stdout/stderr from WASM execution
 * 5. Integrate LLM inference in a CI-friendly way
 */
@jakarta.ws.rs.Path("/llama2c")
@ApplicationScoped
public class Llama2cResource {

    @Inject
    @Named("llama2c")
    WasmQuarkusContext wasmQuarkusContext;

    /**
     * Generate text completion using the llama2.c WASM module.
     *
     * @param prompt The input prompt for text generation
     * @param steps Number of generation steps (default: 256)
     * @param temperature Sampling temperature (default: 0.8)
     * @return Generated text
     */
    @POST
    @jakarta.ws.rs.Path("/generate")
    @jakarta.ws.rs.Consumes(jakarta.ws.rs.core.MediaType.TEXT_PLAIN)
    @jakarta.ws.rs.Produces(jakarta.ws.rs.core.MediaType.TEXT_PLAIN)
    public Response generate(
            String prompt,
            @QueryParam("steps") Integer steps,
            @QueryParam("temperature") Double temperature) throws IOException {

        if (prompt == null || prompt.trim().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Prompt cannot be empty").build();
        }

        try {
            String result = runInference(prompt, steps, temperature);
            return Response.ok(result).build();
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Inference failed: " + e.getMessage()).build();
        }
    }

    /**
     * Health check endpoint to verify the WASM module is loaded.
     */
    @GET
    @jakarta.ws.rs.Path("/health")
    @jakarta.ws.rs.Produces(jakarta.ws.rs.core.MediaType.TEXT_PLAIN)
    public Response health() throws IOException {
        WasmModule wasmModule = wasmQuarkusContext.getWasmModule();
        if (wasmModule == null) {
            return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                    .entity("WASM module not loaded").build();
        }
        return Response.ok("Llama2.c WASM module loaded successfully").build();
    }

    /**
     * Run inference with the llama2.c WASM module.
     *
     * The llama2.c module expects command-line arguments:
     * ./run <model.bin> [-t temperature] [-n steps] [-i prompt]
     */
    private String runInference(String prompt, Integer steps, Double temperature) throws IOException {
        WasmModule wasmModule = wasmQuarkusContext.getWasmModule();
        if (wasmModule == null) {
            throw new IllegalStateException("WASM module not found!");
        }

        // Default parameters
        int numSteps = (steps != null && steps > 0) ? steps : 256;
        double temp = (temperature != null && temperature > 0) ? temperature : 0.8;

        // Capture stdout and stderr
        ByteArrayOutputStream stdout = new ByteArrayOutputStream();
        ByteArrayOutputStream stderr = new ByteArrayOutputStream();

        // Get the path to the wasm resources directory from classpath
        // This works both in dev/test mode and in production
        java.net.URL resourceUrl = getClass().getClassLoader().getResource("wasm/stories15M.bin");
        if (resourceUrl == null) {
            throw new IllegalStateException("Model file not found in classpath: wasm/stories15M.bin");
        }

        Path resourcesPath;
        try {
            // Convert URL to Path - handles both file:// and jar:// URLs
            if (resourceUrl.getProtocol().equals("file")) {
                resourcesPath = Paths.get(resourceUrl.toURI()).getParent();
                System.out.println("DEBUG: Resource URL: " + resourceUrl);
                System.out.println("DEBUG: Resources path: " + resourcesPath);
                System.out.println("DEBUG: Resources path absolute: " + resourcesPath.toAbsolutePath());
                System.out.println("DEBUG: Files in directory: " + java.nio.file.Files.list(resourcesPath)
                        .map(p -> p.getFileName().toString()).collect(java.util.stream.Collectors.joining(", ")));
            } else {
                // For jar:// URLs, we need to extract to temp directory
                throw new IllegalStateException("Model must be accessible as a file, not from JAR");
            }
        } catch (java.net.URISyntaxException e) {
            throw new IOException("Failed to resolve resource path", e);
        }

        // Build command-line arguments for llama2.c
        // Format: ./run <model> -t <temp> -n <steps> -i <prompt>
        // The model path must be relative to the preopened directory
        java.util.List<String> args = java.util.Arrays.asList(
                "llama2c.wasm", // argv[0] - program name
                "stories15M.bin", // argv[1] - model path (just filename, in current dir)
                "-t", String.valueOf(temp), // temperature
                "-n", String.valueOf(numSteps), // number of steps
                "-i", prompt // input prompt
        );

        // Create WASI options with preopened directory for model access
        // Map the resources directory as "." (current directory) for the WASM module
        WasiOptions options = WasiOptions.builder()
                .withStdout(stdout)
                .withStderr(stderr)
                .withArguments(args)
                .withDirectory(".", resourcesPath) // Map host path to "." in guest
                .build();

        WasiPreview1 wasi = WasiPreview1.builder()
                .withOptions(options)
                .build();

        Store store = new Store().addFunction(wasi.toHostFunctions());

        // Create instance with WASI support
        Instance instance = Instance.builder(wasmModule)
                .withMachineFactory(wasmQuarkusContext.getMachineFactory())
                .withImportValues(store.toImportValues())
                .withStart(false) // Don't auto-run _start
                .build();

        // Run the WASM module
        try {
            ExportFunction start = instance.export("_start");
            start.apply();
        } catch (com.dylibso.chicory.wasi.WasiExitException e) {
            // Expected - llama2.c exits after completion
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


