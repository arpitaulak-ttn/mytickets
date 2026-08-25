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

import static com.mytickets.core.repository.RepositoryConstants.TICKETS_ROOT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.apache.sling.api.resource.PersistenceException;
import org.apache.sling.api.resource.ResourceResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.mytickets.core.domain.Ticket;
import com.mytickets.core.domain.TicketPriority;
import com.mytickets.core.domain.TicketStatus;
import com.mytickets.core.testcontext.AppAemContext;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class JcrTicketRepositoryTest {

    private final AemContext context = AppAemContext.newAemContext();

    private JcrTicketRepository repository;

    @BeforeEach
    void setUp() {
        repository = new JcrTicketRepository();
        context.create().resource(TICKETS_ROOT, Map.of("jcr:primaryType", "sling:Folder"));
    }

    @Test
    void createAndFindById() throws PersistenceException {
        Ticket ticket = sampleTicket("ticket-1", TicketStatus.OPEN);
        ResourceResolver resolver = context.resourceResolver();

        repository.create(resolver, ticket);
        resolver.commit();

        assertTrue(repository.findById(resolver, "ticket-1").isPresent());
        Ticket loaded = repository.findById(resolver, "ticket-1").get();
        assertEquals("Sample title", loaded.getTitle());
        assertEquals(TicketPriority.HIGH, loaded.getPriority());
        assertEquals("agent1", loaded.getAssignedTo());
    }

    @Test
    void updateTicket() throws PersistenceException {
        Ticket ticket = sampleTicket("ticket-2", TicketStatus.OPEN);
        ResourceResolver resolver = context.resourceResolver();
        repository.create(resolver, ticket);
        resolver.commit();

        Ticket updated = ticket.toBuilder()
                .title("Updated title")
                .description("Updated description")
                .priority(TicketPriority.LOW)
                .status(TicketStatus.IN_PROGRESS)
                .assignedTo(null)
                .updatedAt("2026-08-24T12:00:00Z")
                .build();
        repository.update(resolver, updated);
        resolver.commit();

        Ticket loaded = repository.findById(resolver, "ticket-2").get();
        assertEquals("Updated title", loaded.getTitle());
        assertEquals(TicketPriority.LOW, loaded.getPriority());
        assertEquals(TicketStatus.IN_PROGRESS, loaded.getStatus());
        assertEquals(null, loaded.getAssignedTo());
    }

    @Test
    void findAllWithStatusAndKeywordFilters() throws PersistenceException {
        ResourceResolver resolver = context.resourceResolver();
        repository.create(resolver, sampleTicket("ticket-open", TicketStatus.OPEN));
        repository.create(resolver, sampleTicket("ticket-progress", TicketStatus.IN_PROGRESS)
                .toBuilder().id("ticket-progress").title("Billing issue").build());
        resolver.commit();

        List<Ticket> openTickets = repository.findAll(resolver, TicketStatus.OPEN, null);
        assertEquals(1, openTickets.size());

        List<Ticket> keywordMatches = repository.findAll(resolver, null, "billing");
        assertEquals(1, keywordMatches.size());
        assertEquals("ticket-progress", keywordMatches.get(0).getId());

        List<Ticket> combined = repository.findAll(resolver, TicketStatus.IN_PROGRESS, "billing");
        assertEquals(1, combined.size());
    }

    @Test
    void existsReturnsFalseForMissingTicket() {
        assertFalse(repository.exists(context.resourceResolver(), "missing-ticket"));
    }

    private static Ticket sampleTicket(String id, TicketStatus status) {
        return Ticket.builder()
                .id(id)
                .title("Sample title")
                .description("Sample description")
                .priority(TicketPriority.HIGH)
                .status(status)
                .assignedTo("agent1")
                .createdBy("admin")
                .createdAt("2026-08-24T10:00:00Z")
                .updatedAt("2026-08-24T10:00:00Z")
                .build();
    }
}
