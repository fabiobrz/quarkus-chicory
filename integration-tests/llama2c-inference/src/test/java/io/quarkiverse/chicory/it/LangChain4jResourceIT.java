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

import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * Integration test for LangChain4j + Chicory in native mode.
 *
 * This test runs the same tests as LangChain4jResourceTest but in native mode,
 * verifying that the integration works correctly when compiled to native binary.
 */
@QuarkusIntegrationTest
public class LangChain4jResourceIT extends LangChain4jResourceTest {
    // Inherits all tests from LangChain4jResourceTest
    // Runs them in native mode
    // Timeout configuration is inherited from parent class
}

// Made with Bob
