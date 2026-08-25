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
package com.mytickets.core.repository;

import static com.mytickets.core.repository.RepositoryConstants.COMMENT_RESOURCE_TYPE;
import static com.mytickets.core.repository.RepositoryConstants.PN_CREATED_AT;
import static com.mytickets.core.repository.RepositoryConstants.PN_CREATED_BY;
import static com.mytickets.core.repository.RepositoryConstants.PN_ID;
import static com.mytickets.core.repository.RepositoryConstants.PN_MESSAGE;
import static com.mytickets.core.repository.RepositoryConstants.PN_TICKET_ID;

import java.util.HashMap;
import java.util.Map;

import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ValueMap;

import com.mytickets.core.domain.Comment;

/**
 * Maps comment resources to domain objects and property maps.
 */
final class CommentMapper {

    private CommentMapper() {
        // utility
    }

    static Comment fromResource(Resource resource) {
        ValueMap properties = resource.getValueMap();
        return new Comment(
                properties.get(PN_ID, String.class),
                properties.get(PN_TICKET_ID, String.class),
                properties.get(PN_MESSAGE, String.class),
                properties.get(PN_CREATED_BY, String.class),
                properties.get(PN_CREATED_AT, String.class));
    }

    static Map<String, Object> toProperties(Comment comment) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("jcr:primaryType", "nt:unstructured");
        properties.put("sling:resourceType", COMMENT_RESOURCE_TYPE);
        properties.put(PN_ID, comment.getId());
        properties.put(PN_TICKET_ID, comment.getTicketId());
        properties.put(PN_MESSAGE, comment.getMessage());
        properties.put(PN_CREATED_BY, comment.getCreatedBy());
        properties.put(PN_CREATED_AT, comment.getCreatedAt());
        return properties;
    }
}
