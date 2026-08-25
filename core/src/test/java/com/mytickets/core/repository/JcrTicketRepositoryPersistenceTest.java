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

import java.util.Map;
import java.util.Optional;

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
class JcrTicketRepositoryPersistenceTest {

    private final AemContext context = AppAemContext.newAemContext();

    private JcrTicketRepository repository;

    @BeforeEach
    void setUp() {
        repository = new JcrTicketRepository();
        context.create().resource(TICKETS_ROOT, Map.of("jcr:primaryType", "sling:Folder"));
    }

    @Test
    void findByIdReturnsEmptyForMissingTicket() {
        Optional<Ticket> result = repository.findById(context.resourceResolver(), "does-not-exist");

        assertFalse(result.isPresent());
    }

    @Test
    void createPersistsAllTicketProperties() throws PersistenceException {
        Ticket ticket = Ticket.builder()
                .id("ticket-abc")
                .title("Title")
                .description("Description")
                .priority(TicketPriority.CRITICAL)
                .status(TicketStatus.RESOLVED)
                .assignedTo("agent1")
                .createdBy("admin")
                .createdAt("2026-08-24T10:00:00Z")
                .updatedAt("2026-08-24T11:00:00Z")
                .build();

        ResourceResolver resolver = context.resourceResolver();
        repository.create(resolver, ticket);
        resolver.commit();

        Ticket loaded = repository.findById(resolver, "ticket-abc").orElseThrow();
        assertEquals("ticket-abc", loaded.getId());
        assertEquals("Title", loaded.getTitle());
        assertEquals("Description", loaded.getDescription());
        assertEquals(TicketPriority.CRITICAL, loaded.getPriority());
        assertEquals(TicketStatus.RESOLVED, loaded.getStatus());
        assertEquals("agent1", loaded.getAssignedTo());
        assertEquals("admin", loaded.getCreatedBy());
        assertEquals("2026-08-24T10:00:00Z", loaded.getCreatedAt());
        assertEquals("2026-08-24T11:00:00Z", loaded.getUpdatedAt());
    }

    @Test
    void ticketSurvivesSeparateResolverAccess() throws PersistenceException {
        Ticket ticket = Ticket.builder()
                .id("ticket-separate")
                .title("Separate access")
                .description("Description")
                .priority(TicketPriority.MEDIUM)
                .status(TicketStatus.OPEN)
                .createdBy("admin")
                .createdAt("2026-08-24T10:00:00Z")
                .updatedAt("2026-08-24T10:00:00Z")
                .build();

        ResourceResolver writeResolver = context.resourceResolver();
        repository.create(writeResolver, ticket);
        writeResolver.commit();

        ResourceResolver readResolver = context.resourceResolver();
        assertTrue(repository.exists(readResolver, "ticket-separate"));
        assertEquals("Separate access", repository.findById(readResolver, "ticket-separate").orElseThrow().getTitle());
    }
}
