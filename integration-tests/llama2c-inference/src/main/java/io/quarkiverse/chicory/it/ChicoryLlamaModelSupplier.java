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

import java.util.function.Supplier;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import dev.langchain4j.model.chat.ChatModel;

/**
 * Supplier for ChicoryLlamaModel used by LangChain4j AI Services.
 *
 * This class bridges the gap between:
 * - LangChain4j's @RegisterAiService (needs a Supplier)
 * - Our ChicoryLlamaModel (CDI bean)
 *
 * The supplier pattern allows LangChain4j to obtain the model instance
 * while maintaining proper CDI lifecycle management.
 */
@ApplicationScoped
public class ChicoryLlamaModelSupplier implements Supplier<ChatModel> {

    @Inject
    ChicoryLlamaModel chicoryLlamaModel;

    @Override
    public ChatModel get() {
        return chicoryLlamaModel;
    }
}
