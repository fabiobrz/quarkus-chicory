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
 * Integration tests for Llama2.c WASM-based LLM inference.
 *
 * These tests demonstrate:
 * 1. WASM module loading and initialization
 * 2. Text generation with different parameters
 * 3. Error handling
 * 4. CI-friendly LLM inference
 */
@QuarkusTest
public class Llama2cResourceTest {

    /**
     * RestAssured configuration with extended timeout for WASM inference.
     * WASM inference can take longer than the default 30 second socket timeout.
     */
    protected static final RestAssuredConfig TIMEOUT_CONFIG = RestAssuredConfig.config()
            .httpClient(HttpClientConfig.httpClientConfig()
                    .setParam("http.connection.timeout", 300000)
                    .setParam("http.socket.timeout", 300000));

    @Test
    public void testHealthEndpoint() {
        given()
                .config(TIMEOUT_CONFIG)
                .when()
                .get("/llama2c/health")
                .then()
                .statusCode(200)
                .body(containsString("loaded successfully"));
    }

    @Test
    public void testSimpleGeneration() {
        given()
                .config(TIMEOUT_CONFIG)
                .contentType("text/plain")
                .body("Once upon a time")
                .queryParam("steps", 10) // Very short generation for fast test
                .queryParam("temperature", 0.8)
                .when()
                .post("/llama2c/generate")
                .then()
                .statusCode(200)
                .body(not(emptyString()))
                .body(containsString("Once upon a time")); // Should include the prompt
    }

    @Test
    public void testGenerationWithDifferentPrompt() {
        given()
                .config(TIMEOUT_CONFIG)
                .contentType("text/plain")
                .body("The little robot")
                .queryParam("steps", 10) // Very short generation for fast test
                .queryParam("temperature", 0.8)
                .when()
                .post("/llama2c/generate")
                .then()
                .statusCode(200)
                .body(not(emptyString()));
    }

    @Test
    public void testEmptyPromptReturnsError() {
        given()
                .config(TIMEOUT_CONFIG)
                .contentType("text/plain")
                .body("")
                .when()
                .post("/llama2c/generate")
                .then()
                .statusCode(400)
                .body(containsString("cannot be empty"));
    }

    @Test
    public void testGenerationWithDefaultParameters() {
        // Test without query parameters - should use defaults (but still short for testing)
        given()
                .config(TIMEOUT_CONFIG)
                .contentType("text/plain")
                .body("A tiny dragon")
                .queryParam("steps", 10) // Override default for faster test
                .when()
                .post("/llama2c/generate")
                .then()
                .statusCode(200)
                .body(not(emptyString()));
    }
}
