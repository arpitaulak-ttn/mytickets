/*
 *  Copyright 2026 My Ticket System
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package com.mytickets.core.api.servlet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.apache.sling.api.servlets.HttpConstants;
import org.apache.sling.testing.mock.sling.servlet.MockRequestPathInfo;
import org.apache.sling.testing.mock.sling.servlet.MockSlingHttpServletRequest;
import org.apache.sling.testing.mock.sling.servlet.MockSlingHttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mytickets.core.api.TicketApiConstants;
import com.mytickets.core.domain.InvalidStatusTransitionException;
import com.mytickets.core.domain.TicketNotFoundException;
import com.mytickets.core.domain.UserNotFoundException;
import com.mytickets.core.domain.ValidationException;
import com.mytickets.core.testcontext.AppAemContext;
import com.mytickets.core.testcontext.AuthTestSupport;
import com.mytickets.core.testcontext.PersistenceTestFixtures;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class TicketsApiServletTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final AemContext context = AppAemContext.newAemContext();

    private TicketsApiServlet servlet;

    @BeforeEach
    void setUp() throws Exception {
        PersistenceTestFixtures.applicationHarness(context);
        servlet = context.registerInjectActivateService(new TicketsApiServlet());
        AuthTestSupport.loginAs(context, "admin");
    }

    @Test
    void postCreateTicketReturns201() throws Exception {
        MockSlingHttpServletResponse response = invoke(
                HttpConstants.METHOD_POST,
                TicketApiConstants.BASE_PATH,
                """
                {
                  "title": "Login issue",
                  "description": "Cannot sign in",
                  "priority": "HIGH",
                  "assignedTo": "agent1"
                }
                """);

        assertEquals(201, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertTrue(body.get("id").asText().startsWith("ticket-"));
        assertEquals("Login issue", body.get("title").asText());
        assertEquals("Open", body.get("status").asText());
        assertEquals("HIGH", body.get("priority").asText());
        assertEquals("admin", body.get("createdBy").asText());
    }

    @Test
    void postCreateTicketRejectsServerControlledFields() throws Exception {
        MockSlingHttpServletResponse response = invoke(
                HttpConstants.METHOD_POST,
                TicketApiConstants.BASE_PATH,
                """
                {
                  "title": "Login issue",
                  "description": "Cannot sign in",
                  "priority": "HIGH",
                  "createdBy": "agent1",
                  "status": "Closed"
                }
                """);

        assertEquals(400, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertEquals("VALIDATION_ERROR", body.get("error").get("code").asText());
    }

    @Test
    void postCreateTicketReturns404ForUnknownAssignee() throws Exception {
        MockSlingHttpServletResponse response = invoke(
                HttpConstants.METHOD_POST,
                TicketApiConstants.BASE_PATH,
                """
                {
                  "title": "Login issue",
                  "description": "Cannot sign in",
                  "priority": "HIGH",
                  "assignedTo": "unknown-user"
                }
                """);

        assertEquals(404, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertEquals(UserNotFoundException.ERROR_CODE, body.get("error").get("code").asText());
    }

    @Test
    void getListTicketsReturns200WithoutDescription() throws Exception {
        invoke(HttpConstants.METHOD_POST, TicketApiConstants.BASE_PATH, createTicketJson("Searchable ticket"));

        MockSlingHttpServletResponse response = invoke(
                HttpConstants.METHOD_GET,
                TicketApiConstants.BASE_PATH + "?q=Searchable",
                null);

        assertEquals(200, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertTrue(body.get("items").isArray());
        assertFalse(body.get("items").isEmpty());
        assertFalse(body.get("items").get(0).has("description"));
    }

    @Test
    void getTicketByIdReturns200() throws Exception {
        String ticketId = createTicketAndReturnId();

        MockSlingHttpServletResponse response = invoke(
                HttpConstants.METHOD_GET,
                TicketApiConstants.BASE_PATH + "/" + ticketId,
                null);

        assertEquals(200, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertEquals(ticketId, body.get("id").asText());
        assertNotNull(body.get("description"));
    }

    @Test
    void getTicketByIdReturns404WhenMissing() throws Exception {
        MockSlingHttpServletResponse response = invoke(
                HttpConstants.METHOD_GET,
                TicketApiConstants.BASE_PATH + "/ticket-missing",
                null);

        assertEquals(404, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertEquals(TicketNotFoundException.ERROR_CODE, body.get("error").get("code").asText());
    }

    @Test
    void patchTicketReturns200() throws Exception {
        String ticketId = createTicketAndReturnId();

        MockSlingHttpServletResponse response = invoke(
                "PATCH",
                TicketApiConstants.BASE_PATH + "/" + ticketId,
                """
                {
                  "title": "Updated title"
                }
                """);

        assertEquals(200, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertEquals("Updated title", body.get("title").asText());
    }

    @Test
    void patchTicketRejectsStatusChange() throws Exception {
        String ticketId = createTicketAndReturnId();

        MockSlingHttpServletResponse response = invoke(
                "PATCH",
                TicketApiConstants.BASE_PATH + "/" + ticketId,
                """
                {
                  "status": "Closed"
                }
                """);

        assertEquals(400, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertEquals(ValidationException.ERROR_CODE, body.get("error").get("code").asText());
    }

    @Test
    void postStatusChangeReturns200ForValidTransition() throws Exception {
        String ticketId = createTicketAndReturnId();

        MockSlingHttpServletResponse response = invoke(
                HttpConstants.METHOD_POST,
                TicketApiConstants.BASE_PATH + "/" + ticketId + "/status",
                """
                {
                  "status": "In Progress"
                }
                """);

        assertEquals(200, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertEquals("In Progress", body.get("status").asText());
    }

    @Test
    void postStatusChangeReturns409ForInvalidTransition() throws Exception {
        String ticketId = createTicketAndReturnId();

        invoke(HttpConstants.METHOD_POST, TicketApiConstants.BASE_PATH + "/" + ticketId + "/status",
                """
                { "status": "In Progress" }
                """);
        invoke(HttpConstants.METHOD_POST, TicketApiConstants.BASE_PATH + "/" + ticketId + "/status",
                """
                { "status": "Resolved" }
                """);
        invoke(HttpConstants.METHOD_POST, TicketApiConstants.BASE_PATH + "/" + ticketId + "/status",
                """
                { "status": "Closed" }
                """);

        MockSlingHttpServletResponse response = invoke(
                HttpConstants.METHOD_POST,
                TicketApiConstants.BASE_PATH + "/" + ticketId + "/status",
                """
                {
                  "status": "In Progress"
                }
                """);

        assertEquals(409, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertEquals(InvalidStatusTransitionException.ERROR_CODE, body.get("error").get("code").asText());
    }

    @Test
    void postCommentReturns201() throws Exception {
        String ticketId = createTicketAndReturnId();
        AuthTestSupport.loginAs(context, "agent1");

        MockSlingHttpServletResponse response = invoke(
                HttpConstants.METHOD_POST,
                TicketApiConstants.BASE_PATH + "/" + ticketId + "/comments",
                """
                {
                  "message": "Reproduced the issue"
                }
                """);

        assertEquals(201, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertTrue(body.get("id").asText().startsWith("comment-"));
        assertEquals(ticketId, body.get("ticketId").asText());
        assertEquals("agent1", body.get("createdBy").asText());
    }

    @Test
    void getCommentsReturns200() throws Exception {
        String ticketId = createTicketAndReturnId();
        AuthTestSupport.loginAs(context, "agent1");
        invoke(HttpConstants.METHOD_POST, TicketApiConstants.BASE_PATH + "/" + ticketId + "/comments",
                """
                {
                  "message": "First comment"
                }
                """);

        MockSlingHttpServletResponse response = invoke(
                HttpConstants.METHOD_GET,
                TicketApiConstants.BASE_PATH + "/" + ticketId + "/comments",
                null);

        assertEquals(200, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertEquals(1, body.get("items").size());
    }

    @Test
    void getCommentsReturns404ForMissingTicket() throws Exception {
        MockSlingHttpServletResponse response = invoke(
                HttpConstants.METHOD_GET,
                TicketApiConstants.BASE_PATH + "/ticket-missing/comments",
                null);

        assertEquals(404, response.getStatus());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        MockSlingHttpServletResponse response = invoke(
                HttpConstants.METHOD_POST,
                TicketApiConstants.BASE_PATH,
                "{ invalid json");

        assertEquals(400, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertEquals(TicketApiConstants.ERROR_CODE_INVALID_REQUEST, body.get("error").get("code").asText());
    }

    @Test
    void unknownRouteReturns404() throws Exception {
        MockSlingHttpServletResponse response = invoke(
                HttpConstants.METHOD_GET,
                TicketApiConstants.BASE_PATH + "/ticket-123/unknown",
                null);

        assertEquals(404, response.getStatus());
    }

    private String createTicketAndReturnId() throws Exception {
        MockSlingHttpServletResponse response = invoke(
                HttpConstants.METHOD_POST,
                TicketApiConstants.BASE_PATH,
                createTicketJson("Sample ticket"));
        return MAPPER.readTree(response.getOutputAsString()).get("id").asText();
    }

    private static String createTicketJson(String title) {
        return """
                {
                  "title": "%s",
                  "description": "Sample description",
                  "priority": "MEDIUM"
                }
                """.formatted(title);
    }

    private MockSlingHttpServletResponse invoke(String method, String pathAndQuery, String jsonBody) throws Exception {
        int queryIndex = pathAndQuery.indexOf('?');
        String resourcePath = queryIndex >= 0 ? pathAndQuery.substring(0, queryIndex) : pathAndQuery;
        String queryString = queryIndex >= 0 ? pathAndQuery.substring(queryIndex + 1) : null;

        context.request().setMethod(method);
        MockRequestPathInfo requestPathInfo = (MockRequestPathInfo) context.request().getRequestPathInfo();
        requestPathInfo.setResourcePath(resourcePath);
        if (queryString != null) {
            context.request().setQueryString(queryString);
            for (String pair : queryString.split("&")) {
                String[] parts = pair.split("=", 2);
                context.request().addRequestParameter(parts[0], parts.length > 1 ? parts[1] : "");
            }
        }
        if (jsonBody != null) {
            context.request().setContentType(TicketApiConstants.CONTENT_TYPE_JSON);
            context.request().setContent(jsonBody.getBytes(StandardCharsets.UTF_8));
        } else {
            context.request().setContent(null);
        }

        MockSlingHttpServletRequest request = context.request();
        MockSlingHttpServletResponse response = context.response();
        response.reset();
        servlet.service(request, response);
        return response;
    }
}
