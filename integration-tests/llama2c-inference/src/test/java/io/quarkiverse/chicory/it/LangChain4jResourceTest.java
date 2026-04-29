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

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.not;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;

/**
 * Integration tests for LangChain4j + Chicory integration.
 *
 * These tests verify:
 * - AI Service injection and execution
 * - System message configuration
 * - User message templates
 * - Message conversion and prompt construction
 * - WASM-based LLM inference via LangChain4j
 */
@QuarkusTest
public class LangChain4jResourceTest {

    /**
     * RestAssured configuration with extended timeout for WASM inference.
     * WASM inference can take longer than the default 30 second socket timeout.
     */
    private static final RestAssuredConfig TIMEOUT_CONFIG = RestAssuredConfig.config()
            .httpClient(HttpClientConfig.httpClientConfig()
                    .setParam("http.connection.timeout", 300000)
                    .setParam("http.socket.timeout", 300000));

    /**
     * Test health check endpoint.
     */
    @Test
    public void testHealth() {
        given()
                .config(TIMEOUT_CONFIG)
                .when().get("/langchain4j/health")
                .then()
                .statusCode(200)
                .body(containsString("healthy"));
    }

    /**
     * Test story generation with LangChain4j AI Service.
     *
     * Verifies:
     * - @RegisterAiService works
     * - @SystemMessage is applied
     * - @UserMessage template with {topic} variable
     * - ChicoryLlamaModel is invoked
     * - Response is generated
     */
    @Test
    public void testGenerateStory() {
        given()
                .config(TIMEOUT_CONFIG)
                .contentType("text/plain")
                .body("dragons")
                .when().post("/langchain4j/story")
                .then()
                .statusCode(200)
                .body(not(emptyString()));
    }

    /**
     * Test story continuation with LangChain4j.
     *
     * Verifies:
     * - Story continuation pattern
     * - Multiple message handling
     */
    @Test
    public void testContinueStory() {
        given()
                .config(TIMEOUT_CONFIG)
                .contentType("text/plain")
                .body("Once upon a time, there was a brave knight")
                .when().post("/langchain4j/continue")
                .then()
                .statusCode(200)
                .body(not(emptyString()));
    }

    /**
     * Test simple chat without system message.
     *
     * Verifies:
     * - Basic chat functionality
     * - Direct message passing
     */
    @Test
    public void testChat() {
        given()
                .config(TIMEOUT_CONFIG)
                .contentType("text/plain")
                .body("Tell me a story")
                .when().post("/langchain4j/chat")
                .then()
                .statusCode(200)
                .body(not(emptyString()));
    }

    /**
     * Test error handling with empty input.
     */
    @Test
    public void testEmptyTopic() {
        given()
                .config(TIMEOUT_CONFIG)
                .contentType("text/plain")
                .body("")
                .when().post("/langchain4j/story")
                .then()
                .statusCode(400)
                .body(containsString("cannot be empty"));
    }

    /**
     * Test error handling with null input.
     */
    @Test
    public void testNullTopic() {
        given()
                .config(TIMEOUT_CONFIG)
                .contentType("text/plain")
                .when().post("/langchain4j/story")
                .then()
                .statusCode(400);
    }
}
