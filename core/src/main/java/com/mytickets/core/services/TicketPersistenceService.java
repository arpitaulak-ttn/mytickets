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

import java.time.Instant;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.resource.LoginException;
import org.apache.sling.api.resource.PersistenceException;
import org.apache.sling.api.resource.ResourceResolver;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import com.mytickets.core.domain.Ticket;
import com.mytickets.core.domain.TicketNotFoundException;
import com.mytickets.core.domain.TicketPriority;
import com.mytickets.core.domain.TicketStatus;
import com.mytickets.core.domain.ValidationException;
import com.mytickets.core.repository.IdGenerator;
import com.mytickets.core.repository.TicketRepository;
import com.mytickets.core.statemachine.TicketStateMachine;

/**
 * Coordinates ticket validation and JCR persistence.
 */
@Component(service = TicketPersistenceService.class)
public class TicketPersistenceService {

    @Reference
    private ServiceResourceResolverSupplier resourceResolverProvider;

    @Reference
    private TicketRepository ticketRepository;

    @Reference
    private UserValidationService userValidationService;

    @Reference
    private TicketStateMachine ticketStateMachine;

    public Ticket createTicket(String title, String description, TicketPriority priority, String createdBy,
            String assignedTo) {
        validateTicketFields(title, description, priority);
        try (ResourceResolver resolver = resourceResolverProvider.getServiceResourceResolver()) {
            userValidationService.requireExistingUser(resolver, "createdBy", createdBy);
            userValidationService.requireExistingUserIfPresent(resolver, "assignedTo", assignedTo);

            String now = Instant.now().toString();
            Ticket ticket = Ticket.builder()
                    .id(IdGenerator.newTicketId())
                    .title(title.trim())
                    .description(description.trim())
                    .priority(priority)
                    .status(TicketStatus.OPEN)
                    .assignedTo(StringUtils.trimToNull(assignedTo))
                    .createdBy(createdBy)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();
            ticketRepository.create(resolver, ticket);
            resolver.commit();
            return ticket;
        } catch (LoginException | PersistenceException e) {
            throw new IllegalStateException("Failed to create ticket", e);
        }
    }

    public Ticket updateTicket(String ticketId, String title, String description, TicketPriority priority,
            String assignedTo) {
        validateTicketFields(title, description, priority);
        try (ResourceResolver resolver = resourceResolverProvider.getServiceResourceResolver()) {
            userValidationService.requireExistingUserIfPresent(resolver, "assignedTo", assignedTo);

            Ticket existing = ticketRepository.findById(resolver, ticketId)
                    .orElseThrow(() -> new TicketNotFoundException(ticketId));

            Ticket updated = existing.toBuilder()
                    .title(title.trim())
                    .description(description.trim())
                    .priority(priority)
                    .assignedTo(StringUtils.trimToNull(assignedTo))
                    .updatedAt(Instant.now().toString())
                    .build();
            ticketRepository.update(resolver, updated);
            resolver.commit();
            return updated;
        } catch (LoginException | PersistenceException e) {
            throw new IllegalStateException("Failed to update ticket", e);
        }
    }

    public Ticket updateTicketStatus(String ticketId, TicketStatus newStatus) {
        try (ResourceResolver resolver = resourceResolverProvider.getServiceResourceResolver()) {
            Ticket existing = ticketRepository.findById(resolver, ticketId)
                    .orElseThrow(() -> new TicketNotFoundException(ticketId));

            TicketStatus transitionedStatus = ticketStateMachine.transition(existing.getStatus(), newStatus);
            Ticket updated = existing.toBuilder()
                    .status(transitionedStatus)
                    .updatedAt(Instant.now().toString())
                    .build();
            ticketRepository.update(resolver, updated);
            resolver.commit();
            return updated;
        } catch (LoginException | PersistenceException e) {
            throw new IllegalStateException("Failed to update ticket status", e);
        }
    }

    public Ticket getTicket(String ticketId) {
        try (ResourceResolver resolver = resourceResolverProvider.getServiceResourceResolver()) {
            return ticketRepository.findById(resolver, ticketId)
                    .orElseThrow(() -> new TicketNotFoundException(ticketId));
        } catch (LoginException e) {
            throw new IllegalStateException("Failed to load ticket", e);
        }
    }

    public List<Ticket> listTickets(TicketStatus status, String keyword) {
        try (ResourceResolver resolver = resourceResolverProvider.getServiceResourceResolver()) {
            return ticketRepository.findAll(resolver, status, keyword);
        } catch (LoginException e) {
            throw new IllegalStateException("Failed to list tickets", e);
        }
    }

    private static void validateTicketFields(String title, String description, TicketPriority priority) {
        if (StringUtils.isBlank(title)) {
            throw new ValidationException("title", "Title is required");
        }
        if (StringUtils.isBlank(description)) {
            throw new ValidationException("description", "Description is required");
        }
        if (priority == null) {
            throw new ValidationException("priority", "Priority is required");
        }
    }
}
