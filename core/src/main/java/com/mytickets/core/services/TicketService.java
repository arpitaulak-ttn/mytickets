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
package com.mytickets.core.services;

import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.resource.ResourceResolver;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import com.mytickets.core.domain.InvalidStatusTransitionException;
import com.mytickets.core.domain.Ticket;
import com.mytickets.core.domain.TicketPriority;
import com.mytickets.core.domain.TicketStatus;
import com.mytickets.core.domain.ValidationException;
import com.mytickets.core.security.TicketAuthorizationService;
import com.mytickets.core.services.dto.CreateTicketRequest;
import com.mytickets.core.services.dto.TicketListResult;
import com.mytickets.core.services.dto.UpdateTicketRequest;

/**
 * Application service for ticket operations. Sits above persistence and below the HTTP/API layer.
 */
@Component(service = TicketService.class)
public class TicketService {

    @Reference
    private TicketPersistenceService ticketPersistenceService;

    @Reference
    private TicketAuthorizationService authorizationService;

    public Ticket createTicket(ResourceResolver resourceResolver, CreateTicketRequest request) {
        validateCreateRequest(request);
        String callerUserId = authorizationService.getAuthenticatedUserId(resourceResolver);
        authorizationService.validateAssignee(resourceResolver, request.getAssignedTo());
        TicketPriority priority = TicketValueParser.parsePriority(request.getPriority());
        return ticketPersistenceService.createTicket(
                request.getTitle(),
                request.getDescription(),
                priority,
                callerUserId,
                request.getAssignedTo());
    }

    public Ticket getTicket(String ticketId) {
        return ticketPersistenceService.getTicket(ticketId);
    }

    public TicketListResult listTickets(String keyword, String statusFilter) {
        TicketStatus status = TicketValueParser.parseOptionalStatusFilter(statusFilter);
        return new TicketListResult(ticketPersistenceService.listTickets(status, keyword));
    }

    public Ticket updateTicket(ResourceResolver resourceResolver, String ticketId, UpdateTicketRequest request) {
        if (!request.isTitleSet() && !request.isDescriptionSet()
                && !request.isPrioritySet() && !request.isAssignedToSet()) {
            throw new ValidationException("request", "At least one field must be provided for update");
        }

        Ticket existing = ticketPersistenceService.getTicket(ticketId);

        String title = request.isTitleSet() ? request.getTitle() : existing.getTitle();
        String description = request.isDescriptionSet() ? request.getDescription() : existing.getDescription();
        TicketPriority priority = request.isPrioritySet()
                ? TicketValueParser.parsePriority(request.getPriority())
                : existing.getPriority();
        String assignedTo = request.isAssignedToSet() ? request.getAssignedTo() : existing.getAssignedTo();
        authorizationService.validateAssignee(resourceResolver, assignedTo);

        return ticketPersistenceService.updateTicket(ticketId, title, description, priority, assignedTo);
    }

    /**
     * Changes ticket status using the state machine.
     *
     * @throws ValidationException for unrecognized status values
     * @throws InvalidStatusTransitionException when the transition is not allowed (maps to HTTP 409)
     */
    public Ticket changeTicketStatus(String ticketId, String status) {
        TicketStatus targetStatus = TicketValueParser.parseStatus(status);
        return ticketPersistenceService.updateTicketStatus(ticketId, targetStatus);
    }

    private static void validateCreateRequest(CreateTicketRequest request) {
        if (request == null) {
            throw new ValidationException("request", "Request is required");
        }
        if (StringUtils.isBlank(request.getTitle())) {
            throw new ValidationException("title", "Title is required");
        }
        if (StringUtils.isBlank(request.getDescription())) {
            throw new ValidationException("description", "Description is required");
        }
        if (StringUtils.isBlank(request.getPriority())) {
            throw new ValidationException("priority", "Priority is required");
        }
    }
}
