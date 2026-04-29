package io.quarkiverse.chicory.it;

import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * Integration test for native mode.
 *
 * This test runs the same tests as Llama2cResourceTest but in native mode,
 * ensuring that the WASM integration works correctly when compiled to native.
 */
@QuarkusIntegrationTest
public class Llama2cResourceIT extends Llama2cResourceTest {
    // Inherits all tests from Llama2cResourceTest
    // Will run in native mode when -Dnative is specified
}


