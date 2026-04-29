package io.quarkiverse.chicory.it;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.not;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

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

    @Test
    public void testHealthEndpoint() {
        given()
                .when()
                .get("/llama2c/health")
                .then()
                .statusCode(200)
                .body(containsString("loaded successfully"));
    }

    @Test
    public void testSimpleGeneration() {
        given()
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


