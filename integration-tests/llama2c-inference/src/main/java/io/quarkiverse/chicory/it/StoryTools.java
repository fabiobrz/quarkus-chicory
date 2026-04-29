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

import jakarta.enterprise.context.ApplicationScoped;

import dev.langchain4j.agent.tool.Tool;

/**
 * Tool provider demonstrating LangChain4j @Tool annotations.
 *
 * Tools allow the AI to call Java methods to:
 * - Retrieve information
 * - Perform actions
 * - Access external systems
 *
 * This demonstrates the function calling pattern where the AI can
 * decide when to use these tools based on the conversation context.
 *
 * Note: Function calling requires model support. The tiny llama2.c model
 * doesn't support function calling, but this demonstrates the pattern
 * for when using more capable models.
 */
@ApplicationScoped
public class StoryTools {

    /**
     * Get the current story genre preference.
     *
     * Demonstrates:
     * - @Tool annotation for function calling
     * - Tool description for AI understanding
     * - Simple return value
     */
    @Tool("Get the preferred story genre for the user")
    public String getPreferredGenre() {
        return "fantasy";
    }

    /**
     * Get the maximum story length in words.
     *
     * Demonstrates:
     * - Tool with numeric return value
     * - Configuration-like tool
     */
    @Tool("Get the maximum allowed story length in words")
    public int getMaxStoryLength() {
        return 100;
    }

    /**
     * Check if a topic is appropriate for storytelling.
     *
     * Demonstrates:
     * - Tool with parameters
     * - Boolean return value
     * - Content filtering pattern
     */
    @Tool("Check if a story topic is appropriate and safe")
    public boolean isTopicAppropriate(String topic) {
        // Simple content filter
        String lowerTopic = topic.toLowerCase();
        return !lowerTopic.contains("violence") &&
                !lowerTopic.contains("inappropriate");
    }

    /**
     * Get a random story prompt for inspiration.
     *
     * Demonstrates:
     * - Tool without parameters
     * - Creative assistance pattern
     */
    @Tool("Get a random story prompt for creative inspiration")
    public String getRandomPrompt() {
        String[] prompts = {
                "A mysterious door appears in an old library",
                "A child discovers they can talk to animals",
                "An ancient map leads to an unexpected treasure",
                "A robot learns about human emotions",
                "A time traveler gets stuck in the wrong era"
        };
        int index = (int) (Math.random() * prompts.length);
        return prompts[index];
    }
}
