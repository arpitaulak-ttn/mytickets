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
package com.mytickets.core.api.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;

import javax.servlet.FilterChain;

import org.apache.sling.api.servlets.HttpConstants;
import org.apache.sling.testing.mock.sling.servlet.MockRequestPathInfo;
import org.apache.sling.testing.mock.sling.servlet.MockSlingHttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mytickets.core.api.TicketApiConstants;
import com.mytickets.core.api.servlet.TicketsApiServlet;
import com.mytickets.core.domain.ForbiddenException;
import com.mytickets.core.domain.UnauthorizedException;
import com.mytickets.core.testcontext.AppAemContext;
import com.mytickets.core.testcontext.AuthTestSupport;
import com.mytickets.core.testcontext.PersistenceTestFixtures;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class TicketApiAuthorizationFilterTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final AemContext context = AppAemContext.newAemContext();

    private TicketApiAuthorizationFilter filter;
    private TicketsApiServlet servlet;

    @BeforeEach
    void setUp() throws Exception {
        PersistenceTestFixtures.applicationHarness(context);
        servlet = context.registerInjectActivateService(new TicketsApiServlet());
        filter = context.registerInjectActivateService(new TicketApiAuthorizationFilter());
    }

    @Test
    void anonymousGetReturns401() throws Exception {
        AuthTestSupport.loginAs(context, null);

        MockSlingHttpServletResponse response = invokeThroughFilter(HttpConstants.METHOD_GET,
                TicketApiConstants.BASE_PATH, null);

        assertEquals(401, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertEquals(UnauthorizedException.ERROR_CODE, body.get("error").get("code").asText());
    }

    @Test
    void ticketUserCanReadTickets() throws Exception {
        AuthTestSupport.loginAs(context, "admin");
        invokeThroughFilter(HttpConstants.METHOD_POST, TicketApiConstants.BASE_PATH, """
                {
                  "title": "Readable ticket",
                  "description": "Description",
                  "priority": "LOW"
                }
                """);

        AuthTestSupport.loginAs(context, "ticketuser");
        MockSlingHttpServletResponse response = invokeThroughFilter(HttpConstants.METHOD_GET,
                TicketApiConstants.BASE_PATH, null);

        assertEquals(200, response.getStatus());
    }

    @Test
    void ticketUserCannotCreateTickets() throws Exception {
        AuthTestSupport.loginAs(context, "ticketuser");

        MockSlingHttpServletResponse response = invokeThroughFilter(HttpConstants.METHOD_POST,
                TicketApiConstants.BASE_PATH,
                """
                {
                  "title": "Forbidden create",
                  "description": "Description",
                  "priority": "LOW"
                }
                """);

        assertEquals(403, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertEquals(ForbiddenException.ERROR_CODE, body.get("error").get("code").asText());
    }

    @Test
    void agentCanCreateTickets() throws Exception {
        AuthTestSupport.loginAs(context, "agent1");

        MockSlingHttpServletResponse response = invokeThroughFilter(HttpConstants.METHOD_POST,
                TicketApiConstants.BASE_PATH,
                """
                {
                  "title": "Agent ticket",
                  "description": "Description",
                  "priority": "LOW"
                }
                """);

        assertEquals(201, response.getStatus());
        JsonNode body = MAPPER.readTree(response.getOutputAsString());
        assertEquals("agent1", body.get("createdBy").asText());
    }

    private MockSlingHttpServletResponse invokeThroughFilter(String method, String path, String jsonBody)
            throws Exception {
        context.request().setMethod(method);
        MockRequestPathInfo requestPathInfo = (MockRequestPathInfo) context.request().getRequestPathInfo();
        requestPathInfo.setResourcePath(path);
        if (jsonBody != null) {
            context.request().setContentType(TicketApiConstants.CONTENT_TYPE_JSON);
            context.request().setContent(jsonBody.getBytes(StandardCharsets.UTF_8));
        } else {
            context.request().setContent(null);
        }

        org.apache.sling.api.SlingHttpServletRequest request =
                org.mockito.Mockito.spy(context.request());
        org.mockito.Mockito.when(request.getResourceResolver()).thenReturn(context.resourceResolver());

        MockSlingHttpServletResponse response = context.response();
        response.reset();

        FilterChain chain = (servletRequest, servletResponse) ->
                servlet.service(context.request(), context.response());
        filter.doFilter(request, response, chain);
        return response;
    }
}
