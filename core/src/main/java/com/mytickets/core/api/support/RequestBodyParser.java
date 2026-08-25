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
package com.mytickets.core.api.support;

import java.util.Iterator;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;

import com.fasterxml.jackson.databind.JsonNode;
import com.mytickets.core.domain.ValidationException;
import com.mytickets.core.services.dto.CreateCommentRequest;
import com.mytickets.core.services.dto.CreateTicketRequest;
import com.mytickets.core.services.dto.UpdateTicketRequest;

/**
 * Parses and validates JSON request bodies for the ticket API.
 */
public final class RequestBodyParser {

    private static final Set<String> FORBIDDEN_CREATE_FIELDS = Set.of(
            "id", "status", "createdAt", "updatedAt");

    private static final Set<String> FORBIDDEN_UPDATE_FIELDS = Set.of(
            "id", "status", "createdBy", "createdAt", "updatedAt");

    private static final Set<String> FORBIDDEN_COMMENT_FIELDS = Set.of(
            "id", "ticketId", "createdAt");

    private static final Set<String> ALLOWED_STATUS_FIELDS = Set.of("status");

    private RequestBodyParser() {
        // utility
    }

    public static CreateTicketRequest parseCreateTicket(JsonNode root) {
        requireObject(root, "Request body is required");
        rejectForbiddenFields(root, FORBIDDEN_CREATE_FIELDS);

        String title = textValue(root, "title");
        String description = textValue(root, "description");
        String priority = textValue(root, "priority");
        String createdBy = textValue(root, "createdBy");
        String assignedTo = optionalTextValue(root, "assignedTo");

        return new CreateTicketRequest(title, description, priority, createdBy, assignedTo);
    }

    public static UpdateTicketRequest parseUpdateTicket(JsonNode root) {
        requireObject(root, "Request body is required");
        rejectForbiddenFields(root, FORBIDDEN_UPDATE_FIELDS);

        if (root.has("status")) {
            throw new ValidationException("status", "Status cannot be changed through this endpoint");
        }

        UpdateTicketRequest.Builder builder = UpdateTicketRequest.builder();
        if (root.has("title")) {
            builder.title(textValue(root, "title"));
        }
        if (root.has("description")) {
            builder.description(textValue(root, "description"));
        }
        if (root.has("priority")) {
            builder.priority(textValue(root, "priority"));
        }
        if (root.has("assignedTo")) {
            if (root.get("assignedTo").isNull()) {
                builder.assignedTo(null);
            } else {
                builder.assignedTo(textValue(root, "assignedTo"));
            }
        }

        return builder.build();
    }

    public static String parseStatusChange(JsonNode root) {
        requireObject(root, "Request body is required");
        rejectUnknownFields(root, ALLOWED_STATUS_FIELDS);

        if (!root.hasNonNull("status") || StringUtils.isBlank(root.get("status").asText())) {
            throw new ValidationException("status", "status is required");
        }
        return root.get("status").asText();
    }

    public static CreateCommentRequest parseCreateComment(JsonNode root) {
        requireObject(root, "Request body is required");
        rejectForbiddenFields(root, FORBIDDEN_COMMENT_FIELDS);

        String message = textValue(root, "message");
        String createdBy = textValue(root, "createdBy");

        return new CreateCommentRequest(message, createdBy);
    }

    private static void requireObject(JsonNode root, String message) {
        if (root == null || !root.isObject()) {
            throw new InvalidRequestException(message);
        }
    }

    private static String textValue(JsonNode root, String field) {
        if (!root.has(field) || root.get(field).isNull()) {
            return null;
        }
        return root.get(field).asText();
    }

    private static String optionalTextValue(JsonNode root, String field) {
        if (!root.has(field) || root.get(field).isNull()) {
            return null;
        }
        return root.get(field).asText();
    }

    private static void rejectForbiddenFields(JsonNode root, Set<String> forbiddenFields) {
        Iterator<String> fieldNames = root.fieldNames();
        while (fieldNames.hasNext()) {
            String field = fieldNames.next();
            if (forbiddenFields.contains(field)) {
                throw new ValidationException(field, field + " cannot be set by the client");
            }
        }
    }

    private static void rejectUnknownFields(JsonNode root, Set<String> allowedFields) {
        Iterator<String> fieldNames = root.fieldNames();
        while (fieldNames.hasNext()) {
            String field = fieldNames.next();
            if (!allowedFields.contains(field)) {
                throw new ValidationException(field, "Unexpected field: " + field);
            }
        }
    }
}
