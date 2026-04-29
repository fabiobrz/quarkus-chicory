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
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * REST Resource demonstrating Quarkus Chicory + LangChain4j integration.
 *
 * This resource showcases the complete integration pattern:
 * - Quarkus Chicory (WASM runtime)
 * - Quarkus LangChain4j (AI orchestration)
 * - llama2.c WASM (LLM inference)
 *
 * Key features demonstrated:
 * - @RegisterAiService with automatic CDI injection
 * - @SystemMessage for AI behavior configuration
 * - @UserMessage templates with variable substitution
 * - @Tool annotations for function calling (via ToolProvider)
 * - Structured AI responses via LangChain4j
 */
@Path("/langchain4j")
@ApplicationScoped
public class LangChain4jResource {

    @Inject
    StorytellerAiService storytellerAiService;

    /**
     * Generate a story using LangChain4j AI Service.
     *
     * Demonstrates:
     * - AI Service injection
     * - System message configuration
     * - User message template with variable
     */
    @POST
    @Path("/story")
    @Consumes(MediaType.TEXT_PLAIN)
    @Produces(MediaType.TEXT_PLAIN)
    public Response generateStory(String topic) {
        if (topic == null || topic.trim().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Topic cannot be empty").build();
        }

        try {
            String story = storytellerAiService.generateStory(topic);
            return Response.ok(story).build();
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Story generation failed: " + e.getMessage()).build();
        }
    }

    /**
     * Continue a story using LangChain4j AI Service.
     *
     * Demonstrates:
     * - Story continuation pattern
     * - Multiple message handling
     */
    @POST
    @Path("/continue")
    @Consumes(MediaType.TEXT_PLAIN)
    @Produces(MediaType.TEXT_PLAIN)
    public Response continueStory(String beginning) {
        if (beginning == null || beginning.trim().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Story beginning cannot be empty").build();
        }

        try {
            String continuation = storytellerAiService.continueStory(beginning);
            return Response.ok(continuation).build();
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Story continuation failed: " + e.getMessage()).build();
        }
    }

    /**
     * Simple chat endpoint using LangChain4j AI Service.
     *
     * Demonstrates:
     * - Basic chat without system message
     * - Direct message passing
     */
    @POST
    @Path("/chat")
    @Consumes(MediaType.TEXT_PLAIN)
    @Produces(MediaType.TEXT_PLAIN)
    public Response chat(String message) {
        if (message == null || message.trim().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Message cannot be empty").build();
        }

        try {
            String response = storytellerAiService.chat(message);
            return Response.ok(response).build();
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("Chat failed: " + e.getMessage()).build();
        }
    }

    /**
     * Health check endpoint for LangChain4j integration.
     */
    @GET
    @Path("/health")
    @Produces(MediaType.TEXT_PLAIN)
    public Response health() {
        try {
            // Test if AI service is available
            if (storytellerAiService != null) {
                return Response.ok("LangChain4j + Chicory integration is healthy").build();
            } else {
                return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                        .entity("AI Service not available").build();
            }
        } catch (Exception e) {
            return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                    .entity("Health check failed: " + e.getMessage()).build();
        }
    }
}
