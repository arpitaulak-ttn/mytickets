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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.sling.api.resource.ResourceResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.mytickets.core.domain.InvalidStatusTransitionException;
import com.mytickets.core.domain.Ticket;
import com.mytickets.core.domain.TicketNotFoundException;
import com.mytickets.core.domain.TicketPriority;
import com.mytickets.core.domain.TicketStatus;
import com.mytickets.core.domain.UnauthorizedException;
import com.mytickets.core.domain.UserNotFoundException;
import com.mytickets.core.domain.ValidationException;
import com.mytickets.core.services.dto.CreateTicketRequest;
import com.mytickets.core.services.dto.TicketListResult;
import com.mytickets.core.services.dto.UpdateTicketRequest;
import com.mytickets.core.testcontext.AppAemContext;
import com.mytickets.core.testcontext.AuthTestSupport;
import com.mytickets.core.testcontext.PersistenceTestFixtures;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class TicketServiceTest {

    private final AemContext context = AppAemContext.newAemContext();

    private TicketService ticketService;
    private ResourceResolver resourceResolver;

    @BeforeEach
    void setUp() throws Exception {
        ticketService = PersistenceTestFixtures.applicationHarness(context).ticketService;
        resourceResolver = AuthTestSupport.loginAs(context, "admin");
    }

    private void loginAs(String userId) {
        resourceResolver = AuthTestSupport.loginAs(context, userId);
    }

    @Test
    void createTicketDelegatesToPersistenceWithParsedPriority() {
        Ticket created = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Login issue",
                "Cannot sign in",
                "HIGH",
                "agent1"));

        assertTrue(created.getId().startsWith("ticket-"));
        assertEquals(TicketPriority.HIGH, created.getPriority());
        assertEquals(TicketStatus.OPEN, created.getStatus());
        assertEquals("agent1", created.getAssignedTo());
        assertEquals("admin", created.getCreatedBy());
        assertNotNull(created.getCreatedAt());
        assertNotNull(created.getUpdatedAt());
    }

    @Test
    void createTicketAllowsOptionalAssignedTo() {
        Ticket created = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Title", "Description", "LOW", null));

        assertNull(created.getAssignedTo());
    }

    @Test
    void createTicketDerivesCreatedByFromAuthenticatedUser() throws Exception {
        loginAs("agent1");

        Ticket created = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Title", "Description", "MEDIUM", null));

        assertEquals("agent1", created.getCreatedBy());
    }

    @Test
    void getTicketReturnsPersistedTicket() {
        Ticket created = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Retrieve", "Description", "MEDIUM", null));

        Ticket loaded = ticketService.getTicket(created.getId());

        assertEquals(created.getId(), loaded.getId());
        assertEquals("Retrieve", loaded.getTitle());
    }

    @Test
    void getTicketThrowsForMissingTicket() {
        assertThrows(TicketNotFoundException.class, () -> ticketService.getTicket("missing"));
    }

    @Test
    void listTicketsSupportsKeywordSearchAndStatusFilter() {
        Ticket open = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Billing problem", "Desc", "LOW", null));
        Ticket progress = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Other issue", "Desc", "LOW", null));
        ticketService.changeTicketStatus(progress.getId(), "In Progress");

        TicketListResult keywordMatches = ticketService.listTickets("billing", null);
        TicketListResult statusMatches = ticketService.listTickets(null, "Open");
        TicketListResult combined = ticketService.listTickets("billing", "Open");

        assertEquals(1, keywordMatches.getItems().size());
        assertEquals(open.getId(), keywordMatches.getItems().get(0).getId());
        assertEquals(1, statusMatches.getItems().size());
        assertEquals(open.getId(), statusMatches.getItems().get(0).getId());
        assertEquals(1, combined.getItems().size());
        assertEquals(open.getId(), combined.getItems().get(0).getId());
    }

    @Test
    void updateTicketAppliesOnlyProvidedFields() {
        Ticket created = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Original title",
                "Original description",
                "LOW",
                "agent1"));

        Ticket updated = ticketService.updateTicket(resourceResolver, created.getId(), UpdateTicketRequest.builder()
                .title("Updated title")
                .build());

        assertEquals("Updated title", updated.getTitle());
        assertEquals("Original description", updated.getDescription());
        assertEquals(TicketPriority.LOW, updated.getPriority());
        assertEquals("agent1", updated.getAssignedTo());
        assertEquals(TicketStatus.OPEN, updated.getStatus());
    }

    @Test
    void updateTicketCanChangeAssigneeRegardlessOfStatus() {
        Ticket created = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Title", "Description", "MEDIUM", "agent1"));
        ticketService.changeTicketStatus(created.getId(), "In Progress");
        ticketService.changeTicketStatus(created.getId(), "Resolved");
        ticketService.changeTicketStatus(created.getId(), "Closed");

        Ticket updated = ticketService.updateTicket(resourceResolver, created.getId(), UpdateTicketRequest.builder()
                .assignedTo("agent1")
                .title("Closed but editable")
                .build());

        assertEquals(TicketStatus.CLOSED, updated.getStatus());
        assertEquals("Closed but editable", updated.getTitle());
    }

    @Test
    void changeTicketStatusUsesStateMachine() {
        Ticket created = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Title", "Description", "HIGH", null));

        Ticket updated = ticketService.changeTicketStatus(created.getId(), "In Progress");

        assertEquals(TicketStatus.IN_PROGRESS, updated.getStatus());
    }

    @Test
    void invalidStatusTransitionDoesNotPersist() {
        Ticket created = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Title", "Description", "HIGH", null));
        ticketService.changeTicketStatus(created.getId(), "In Progress");
        ticketService.changeTicketStatus(created.getId(), "Resolved");

        InvalidStatusTransitionException ex = assertThrows(InvalidStatusTransitionException.class,
                () -> ticketService.changeTicketStatus(created.getId(), "Cancelled"));
        assertEquals(InvalidStatusTransitionException.ERROR_CODE, ex.getErrorCode());
        assertEquals(TicketStatus.RESOLVED, ticketService.getTicket(created.getId()).getStatus());
    }

    @Test
    void createTicketRequiresAuthentication() throws Exception {
        loginAs(null);

        assertThrows(UnauthorizedException.class, () -> ticketService.createTicket(resourceResolver,
                new CreateTicketRequest("Title", "Description", "HIGH", null)));
    }

    @Test
    void createTicketRejectsInvalidPriority() {
        assertThrows(ValidationException.class, () -> ticketService.createTicket(resourceResolver,
                new CreateTicketRequest("Title", "Description", "URGENT", null)));
    }

    @Test
    void createTicketRejectsNonAgentAssignee() {
        ValidationException ex = assertThrows(ValidationException.class, () -> ticketService.createTicket(
                resourceResolver, new CreateTicketRequest("Title", "Description", "HIGH", "ticketuser")));
        assertEquals("assignedTo", ex.getField());
    }

    @Test
    void createTicketRejectsUnknownAssignedTo() {
        assertThrows(UserNotFoundException.class, () -> ticketService.createTicket(resourceResolver,
                new CreateTicketRequest("Title", "Description", "HIGH", "unknown-agent")));
    }

    @Test
    void updateTicketRejectsUnknownAssignedTo() {
        Ticket created = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Title", "Description", "LOW", null));

        assertThrows(UserNotFoundException.class, () -> ticketService.updateTicket(resourceResolver, created.getId(),
                UpdateTicketRequest.builder().assignedTo("unknown-agent").build()));
    }

    @Test
    void listTicketsRejectsInvalidStatusFilter() {
        assertThrows(ValidationException.class, () -> ticketService.listTickets(null, "Not A Status"));
    }

    @Test
    void changeTicketStatusRejectsInvalidStatusValue() {
        Ticket created = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Title", "Description", "LOW", null));

        assertThrows(ValidationException.class,
                () -> ticketService.changeTicketStatus(created.getId(), "Not A Status"));
    }

    @Test
    void updateTicketRejectsEmptyRequest() {
        Ticket created = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Title", "Description", "LOW", null));

        assertThrows(ValidationException.class,
                () -> ticketService.updateTicket(resourceResolver, created.getId(),
                        UpdateTicketRequest.builder().build()));
    }

    @Test
    void assigneeValidationIsDistinctFromValidationException() {
        UserNotFoundException userEx = assertThrows(UserNotFoundException.class, () -> ticketService.createTicket(
                resourceResolver, new CreateTicketRequest("Title", "Description", "HIGH", "unknown-agent")));
        ValidationException validationEx = assertThrows(ValidationException.class, () -> ticketService.createTicket(
                resourceResolver, new CreateTicketRequest(" ", "Description", "HIGH", null)));

        assertNotEquals(userEx.getClass(), validationEx.getClass());
        assertTrue(userEx instanceof UserNotFoundException);
        assertTrue(validationEx instanceof ValidationException);
    }
}
