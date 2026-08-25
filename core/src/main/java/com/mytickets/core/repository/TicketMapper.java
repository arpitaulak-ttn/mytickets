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

import static com.mytickets.core.repository.RepositoryConstants.PN_ASSIGNED_TO;
import static com.mytickets.core.repository.RepositoryConstants.PN_CREATED_AT;
import static com.mytickets.core.repository.RepositoryConstants.PN_CREATED_BY;
import static com.mytickets.core.repository.RepositoryConstants.PN_DESCRIPTION;
import static com.mytickets.core.repository.RepositoryConstants.PN_ID;
import static com.mytickets.core.repository.RepositoryConstants.PN_PRIORITY;
import static com.mytickets.core.repository.RepositoryConstants.PN_STATUS;
import static com.mytickets.core.repository.RepositoryConstants.PN_TITLE;
import static com.mytickets.core.repository.RepositoryConstants.PN_UPDATED_AT;
import static com.mytickets.core.repository.RepositoryConstants.TICKET_RESOURCE_TYPE;

import java.util.HashMap;
import java.util.Map;

import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ValueMap;

import com.mytickets.core.domain.Ticket;
import com.mytickets.core.domain.TicketPriority;
import com.mytickets.core.domain.TicketStatus;

/**
 * Maps ticket resources to domain objects and property maps.
 */
final class TicketMapper {

    private TicketMapper() {
        // utility
    }

    static Ticket fromResource(Resource resource) {
        ValueMap properties = resource.getValueMap();
        String assignedTo = properties.get(PN_ASSIGNED_TO, String.class);
        return Ticket.builder()
                .id(properties.get(PN_ID, String.class))
                .title(properties.get(PN_TITLE, String.class))
                .description(properties.get(PN_DESCRIPTION, String.class))
                .priority(TicketPriority.fromValue(properties.get(PN_PRIORITY, String.class)))
                .status(TicketStatus.fromValue(properties.get(PN_STATUS, String.class)))
                .assignedTo(assignedTo)
                .createdBy(properties.get(PN_CREATED_BY, String.class))
                .createdAt(properties.get(PN_CREATED_AT, String.class))
                .updatedAt(properties.get(PN_UPDATED_AT, String.class))
                .build();
    }

    static Map<String, Object> toProperties(Ticket ticket) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("jcr:primaryType", "nt:unstructured");
        properties.put("sling:resourceType", TICKET_RESOURCE_TYPE);
        properties.put(PN_ID, ticket.getId());
        properties.put(PN_TITLE, ticket.getTitle());
        properties.put(PN_DESCRIPTION, ticket.getDescription());
        properties.put(PN_PRIORITY, ticket.getPriority().getValue());
        properties.put(PN_STATUS, ticket.getStatus().getValue());
        if (ticket.getAssignedTo() != null) {
            properties.put(PN_ASSIGNED_TO, ticket.getAssignedTo());
        }
        properties.put(PN_CREATED_BY, ticket.getCreatedBy());
        properties.put(PN_CREATED_AT, ticket.getCreatedAt());
        properties.put(PN_UPDATED_AT, ticket.getUpdatedAt());
        return properties;
    }
}
