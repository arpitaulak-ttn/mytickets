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
package com.mytickets.it.tests;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.apache.http.NameValuePair;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.message.BasicNameValuePair;
import org.apache.sling.testing.clients.ClientException;
import org.apache.sling.testing.clients.SlingHttpResponse;

import com.adobe.cq.testing.client.CQClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * HTTP helpers for ticket API integration tests against Publish.
 */
public final class TicketApiHttpSupport {

    public static final String BASE_PATH = "/bin/mytickets/api/tickets";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private TicketApiHttpSupport() {
        // utility
    }

    public static String uniqueTitle(String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }

    public static JsonNode parseJson(SlingHttpResponse response) throws IOException {
        return MAPPER.readTree(response.getContent());
    }

    public static StringEntity jsonEntity(String json) {
        return new StringEntity(json, ContentType.APPLICATION_JSON);
    }

    public static JsonNode createTicket(CQClient client, String title, String description, String priority,
            String assignedTo) throws ClientException, IOException {
        String assignedToField = assignedTo == null ? "" : ",\n  \"assignedTo\": \"" + assignedTo + "\"";
        String body = """
                {
                  "title": "%s",
                  "description": "%s",
                  "priority": "%s"%s
                }
                """.formatted(title, description, priority, assignedToField);
        SlingHttpResponse response = client.doPost(BASE_PATH, jsonEntity(body), 201);
        return parseJson(response);
    }

    public static JsonNode createTicket(CQClient client, String title, String description, String priority)
            throws ClientException, IOException {
        return createTicket(client, title, description, priority, null);
    }

    public static JsonNode getTicket(CQClient client, String ticketId) throws ClientException, IOException {
        SlingHttpResponse response = client.doGet(ticketPath(ticketId), 200);
        return parseJson(response);
    }

    public static JsonNode listTickets(CQClient client, String keyword, String status)
            throws ClientException, IOException {
        SlingHttpResponse response = client.doGet(BASE_PATH, listParams(keyword, status), 200);
        return parseJson(response);
    }

    public static JsonNode updateTicket(CQClient client, String ticketId, String jsonBody)
            throws ClientException, IOException {
        SlingHttpResponse response = client.doPatch(ticketPath(ticketId), jsonEntity(jsonBody),
                Collections.emptyList(), 200);
        return parseJson(response);
    }

    public static SlingHttpResponse changeStatus(CQClient client, String ticketId, String status, int... expectedStatus)
            throws ClientException {
        String body = """
                {
                  "status": "%s"
                }
                """.formatted(status);
        return client.doPost(statusPath(ticketId), jsonEntity(body), expectedStatus);
    }

    public static JsonNode createComment(CQClient client, String ticketId, String message)
            throws ClientException, IOException {
        String body = """
                {
                  "message": "%s"
                }
                """.formatted(message);
        SlingHttpResponse response = client.doPost(commentsPath(ticketId), jsonEntity(body), 201);
        return parseJson(response);
    }

    public static JsonNode listComments(CQClient client, String ticketId) throws ClientException, IOException {
        SlingHttpResponse response = client.doGet(commentsPath(ticketId), 200);
        return parseJson(response);
    }

    public static SlingHttpResponse postJson(CQClient client, String path, String jsonBody, int... expectedStatus)
            throws ClientException {
        return client.doPost(path, jsonEntity(jsonBody), expectedStatus);
    }

    public static SlingHttpResponse patchJson(CQClient client, String path, String jsonBody, int... expectedStatus)
            throws ClientException {
        return client.doPatch(path, jsonEntity(jsonBody), Collections.emptyList(), expectedStatus);
    }

    public static SlingHttpResponse get(CQClient client, String path, int... expectedStatus) throws ClientException {
        return client.doGet(path, expectedStatus);
    }

    public static String ticketPath(String ticketId) {
        return BASE_PATH + "/" + ticketId;
    }

    public static String statusPath(String ticketId) {
        return ticketPath(ticketId) + "/status";
    }

    public static String commentsPath(String ticketId) {
        return ticketPath(ticketId) + "/comments";
    }

    public static List<NameValuePair> listParams(String keyword, String status) {
        List<NameValuePair> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            params.add(new BasicNameValuePair("q", keyword));
        }
        if (status != null && !status.isBlank()) {
            params.add(new BasicNameValuePair("status", status));
        }
        return params;
    }

    public static String listPath(String keyword, String status) {
        return BASE_PATH;
    }

    public static String errorCode(SlingHttpResponse response) throws IOException {
        return parseJson(response).path("error").path("code").asText();
    }
}
