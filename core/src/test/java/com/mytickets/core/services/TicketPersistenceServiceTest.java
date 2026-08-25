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

import static com.mytickets.core.repository.RepositoryConstants.TICKETS_ROOT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;

import org.apache.sling.api.resource.LoginException;
import org.apache.sling.api.resource.ResourceResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.mytickets.core.domain.Ticket;
import com.mytickets.core.domain.TicketNotFoundException;
import com.mytickets.core.domain.TicketPriority;
import com.mytickets.core.domain.TicketStatus;
import com.mytickets.core.domain.UserNotFoundException;
import com.mytickets.core.repository.JcrTicketRepository;
import com.mytickets.core.repository.TicketRepository;
import com.mytickets.core.statemachine.TicketStateMachine;
import com.mytickets.core.testcontext.AppAemContext;
import com.mytickets.core.testcontext.RepositoryTestSupport;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class TicketPersistenceServiceTest {

    private final AemContext context = AppAemContext.newAemContext();

    private TicketPersistenceService ticketPersistenceService;

    @BeforeEach
    void setUp() throws Exception {
        context.create().resource(TICKETS_ROOT, Map.of("jcr:primaryType", "sling:Folder"));
        RepositoryTestSupport.registerKnownUsers(context, "admin", "agent1");

        context.registerService(TicketRepository.class, new JcrTicketRepository());
        context.registerService(UserValidationService.class, new UserValidationService());
        context.registerService(TicketStateMachine.class, new TicketStateMachine());
        context.registerService(ServiceResourceResolverSupplier.class, (ServiceResourceResolverSupplier) () ->
                context.resourceResolver());
        ticketPersistenceService = context.registerInjectActivateService(new TicketPersistenceService());
    }

    @Test
    void createTicketPersistsWithServerControlledFields() throws LoginException {
        Ticket ticket = ticketPersistenceService.createTicket(
                "Broken login",
                "Users cannot sign in",
                TicketPriority.HIGH,
                "admin",
                "agent1");

        assertNotNull(ticket.getId());
        assertEquals(TicketStatus.OPEN, ticket.getStatus());
        assertNotNull(ticket.getCreatedAt());
        assertNotNull(ticket.getUpdatedAt());
        assertEquals("agent1", ticket.getAssignedTo());

        Ticket loaded = ticketPersistenceService.getTicket(ticket.getId());
        assertEquals("Broken login", loaded.getTitle());
    }

    @Test
    void createTicketRejectsUnknownAssignee() {
        assertThrows(UserNotFoundException.class, () -> ticketPersistenceService.createTicket(
                "Title",
                "Description",
                TicketPriority.LOW,
                "admin",
                "unknown-agent"));
    }

    @Test
    void updateTicketStatusUsesStateMachine() throws LoginException {
        Ticket created = ticketPersistenceService.createTicket(
                "Title", "Description", TicketPriority.MEDIUM, "admin", null);

        Ticket updated = ticketPersistenceService.updateTicketStatus(created.getId(), TicketStatus.IN_PROGRESS);
        assertEquals(TicketStatus.IN_PROGRESS, updated.getStatus());
    }

    @Test
    void getTicketThrowsWhenMissing() {
        assertThrows(TicketNotFoundException.class, () -> ticketPersistenceService.getTicket("missing"));
    }
}
