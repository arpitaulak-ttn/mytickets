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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.stream.Stream;

import org.apache.sling.api.resource.ResourceResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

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

/**
 * Behavior-focused tests for {@link TicketService}.
 */
@ExtendWith(AemContextExtension.class)
class TicketServiceBehaviorTest {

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

    private Ticket createValidTicket() {
        return ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Unable to access application",
                "User receives an error when logging in.",
                "HIGH",
                "agent1"));
    }

    @Nested
    @DisplayName("Ticket creation")
    class TicketCreation {

        @Test
        void createsTicketWithOpenStatusAndPersistedFields() {
            Ticket created = createValidTicket();

            assertTrue(created.getId().startsWith("ticket-"));
            assertEquals("Unable to access application", created.getTitle());
            assertEquals("User receives an error when logging in.", created.getDescription());
            assertEquals(TicketPriority.HIGH, created.getPriority());
            assertEquals(TicketStatus.OPEN, created.getStatus());
            assertEquals("agent1", created.getAssignedTo());
            assertEquals("admin", created.getCreatedBy());
            assertNotNull(created.getCreatedAt());
            assertNotNull(created.getUpdatedAt());
            assertEquals(created.getCreatedAt(), created.getUpdatedAt());

            Ticket reloaded = ticketService.getTicket(created.getId());
            assertEquals(created.getTitle(), reloaded.getTitle());
        }

        @Test
        void rejectsMissingTitle() {
            ValidationException ex = assertThrows(ValidationException.class, () -> ticketService.createTicket(
                    resourceResolver, new CreateTicketRequest(" ", "Description", "HIGH", null)));
            assertEquals("title", ex.getField());
        }

        @Test
        void rejectsMissingDescription() {
            ValidationException ex = assertThrows(ValidationException.class, () -> ticketService.createTicket(
                    resourceResolver, new CreateTicketRequest("Title", " ", "HIGH", null)));
            assertEquals("description", ex.getField());
        }

        @Test
        void rejectsMissingPriority() {
            ValidationException ex = assertThrows(ValidationException.class, () -> ticketService.createTicket(
                    resourceResolver, new CreateTicketRequest("Title", "Description", null, null)));
            assertEquals("priority", ex.getField());
        }

        @Test
        void requiresAuthentication() throws Exception {
            loginAs(null);
            assertThrows(UnauthorizedException.class, () -> ticketService.createTicket(
                    resourceResolver, new CreateTicketRequest("Title", "Description", "HIGH", null)));
        }

        @Test
        void rejectsNonAgentAssignee() {
            ValidationException ex = assertThrows(ValidationException.class, () -> ticketService.createTicket(
                    resourceResolver, new CreateTicketRequest("Title", "Description", "HIGH", "ticketuser")));
            assertEquals("assignedTo", ex.getField());
        }

        @Test
        void allowsOptionalAssignedTo() {
            Ticket created = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                    "Title", "Description", "MEDIUM", null));

            assertNull(created.getAssignedTo());
            assertNull(ticketService.getTicket(created.getId()).getAssignedTo());
        }

        @Test
        void rejectsInvalidAssignedTo() {
            assertThrows(UserNotFoundException.class, () -> ticketService.createTicket(
                    resourceResolver, new CreateTicketRequest("Title", "Description", "HIGH", "unknown-agent")));
        }
    }

    @Nested
    @DisplayName("Ticket retrieval")
    class TicketRetrieval {

        @Test
        void returnsExistingTicketById() {
            Ticket created = createValidTicket();

            Ticket loaded = ticketService.getTicket(created.getId());

            assertEquals(created.getId(), loaded.getId());
            assertEquals(created.getDescription(), loaded.getDescription());
        }

        @Test
        void throwsForNonexistentTicket() {
            assertThrows(TicketNotFoundException.class, () -> ticketService.getTicket("ticket-does-not-exist"));
        }
    }

    @Nested
    @DisplayName("Ticket update")
    class TicketUpdate {

        @Test
        void updatesProvidedFieldsWithoutChangingStatus() {
            Ticket created = createValidTicket();

            Ticket updated = ticketService.updateTicket(resourceResolver, created.getId(), UpdateTicketRequest.builder()
                    .title("Updated title")
                    .description("Updated description")
                    .priority("LOW")
                    .build());

            assertEquals("Updated title", updated.getTitle());
            assertEquals("Updated description", updated.getDescription());
            assertEquals(TicketPriority.LOW, updated.getPriority());
            assertEquals(TicketStatus.OPEN, updated.getStatus());

            Ticket reloaded = ticketService.getTicket(created.getId());
            assertEquals("Updated title", reloaded.getTitle());
        }

        @Test
        void rejectsUpdateWithBlankTitle() {
            Ticket created = createValidTicket();

            ValidationException ex = assertThrows(ValidationException.class, () -> ticketService.updateTicket(
                    resourceResolver, created.getId(), UpdateTicketRequest.builder().title(" ").build()));
            assertEquals("title", ex.getField());
            assertEquals("Unable to access application", ticketService.getTicket(created.getId()).getTitle());
        }

        @Test
        void reassignsTicketToAnotherUser() {
            Ticket created = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                    "Title", "Description", "MEDIUM", null));

            Ticket updated = ticketService.updateTicket(resourceResolver, created.getId(),
                    UpdateTicketRequest.builder().assignedTo("agent1").build());

            assertEquals("agent1", updated.getAssignedTo());
            assertEquals("agent1", ticketService.getTicket(created.getId()).getAssignedTo());
        }

        @Test
        void preservesCreatedAtAndUpdatesUpdatedAtOnFieldChange() {
            Ticket created = createValidTicket();
            String originalCreatedAt = created.getCreatedAt();
            String originalUpdatedAt = created.getUpdatedAt();

            Ticket updated = ticketService.updateTicket(resourceResolver, created.getId(),
                    UpdateTicketRequest.builder().title("Timestamp check").build());

            assertEquals(originalCreatedAt, updated.getCreatedAt());
            assertNotNull(updated.getUpdatedAt());
            assertTrue(Instant.parse(updated.getUpdatedAt()).compareTo(Instant.parse(originalUpdatedAt)) >= 0);

            Ticket reloaded = ticketService.getTicket(created.getId());
            assertEquals(originalCreatedAt, reloaded.getCreatedAt());
        }
    }

    @Nested
    @DisplayName("Status transitions")
    class StatusTransitions {

        private Ticket ticketInProgress() {
            Ticket ticket = createValidTicket();
            return ticketService.changeTicketStatus(ticket.getId(), "In Progress");
        }

        private Ticket ticketResolved() {
            Ticket ticket = ticketInProgress();
            return ticketService.changeTicketStatus(ticket.getId(), "Resolved");
        }

        @ParameterizedTest(name = "{0} -> {1}")
        @MethodSource("com.mytickets.core.services.TicketServiceBehaviorTest#validTransitionCases")
        void allowsValidTransition(String fromLabel, String toLabel, String[] stepsBeforeTarget) {
            Ticket ticket = createValidTicket();
            for (String step : stepsBeforeTarget) {
                ticket = ticketService.changeTicketStatus(ticket.getId(), step);
            }

            Ticket updated = ticketService.changeTicketStatus(ticket.getId(), toLabel);

            assertEquals(toLabel, updated.getStatus().getValue());
            assertEquals(toLabel, ticketService.getTicket(ticket.getId()).getStatus().getValue());
        }

        @ParameterizedTest(name = "{0} -> {1} is rejected")
        @MethodSource("com.mytickets.core.services.TicketServiceBehaviorTest#invalidTransitionCases")
        void rejectsInvalidTransition(String[] setupSteps, String attemptedStatus, String expectedPersistedStatus) {
            Ticket ticket = createValidTicket();
            for (String step : setupSteps) {
                ticket = ticketService.changeTicketStatus(ticket.getId(), step);
            }
            String ticketId = ticket.getId();

            assertThrows(InvalidStatusTransitionException.class,
                    () -> ticketService.changeTicketStatus(ticketId, attemptedStatus));
            assertEquals(expectedPersistedStatus,
                    ticketService.getTicket(ticketId).getStatus().getValue());
        }
    }

    @Nested
    @DisplayName("Search and filtering")
    class SearchAndFiltering {

        @BeforeEach
        void seedTickets() {
            ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                    "Billing outage", "Payment gateway unavailable", "HIGH", null));
            ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                    "Login issue", "Users cannot sign in to portal", "LOW", null));
            Ticket inProgress = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                    "Email delay", "Messages arrive late", "MEDIUM", null));
            ticketService.changeTicketStatus(inProgress.getId(), "In Progress");
        }

        @Test
        void findsTicketByTitleKeyword() {
            TicketListResult result = ticketService.listTickets("billing", null);

            assertEquals(1, result.getItems().size());
            assertEquals("Billing outage", result.getItems().get(0).getTitle());
        }

        @Test
        void findsTicketByDescriptionKeyword() {
            TicketListResult result = ticketService.listTickets("portal", null);

            assertEquals(1, result.getItems().size());
            assertEquals("Login issue", result.getItems().get(0).getTitle());
        }

        @Test
        void returnsNoMatchesForUnknownKeyword() {
            TicketListResult result = ticketService.listTickets("nonexistent-keyword-xyz", null);

            assertTrue(result.getItems().isEmpty());
        }

        @Test
        void filtersByStatus() {
            TicketListResult result = ticketService.listTickets(null, "In Progress");

            assertEquals(1, result.getItems().size());
            assertEquals(TicketStatus.IN_PROGRESS, result.getItems().get(0).getStatus());
        }

        @Test
        void combinesSearchAndStatusFilter() {
            TicketListResult result = ticketService.listTickets("email", "In Progress");

            assertEquals(1, result.getItems().size());
            assertEquals("Email delay", result.getItems().get(0).getTitle());
        }

        @Test
        void emptySearchReturnsAllTickets() {
            TicketListResult result = ticketService.listTickets(null, null);

            assertEquals(3, result.getItems().size());
        }

        @Test
        void blankKeywordReturnsAllTickets() {
            TicketListResult result = ticketService.listTickets("   ", null);

            assertEquals(3, result.getItems().size());
        }
    }

    static Stream<Arguments> validTransitionCases() {
        return Stream.of(
                Arguments.of("Open", "In Progress", new String[] {}),
                Arguments.of("In Progress", "Resolved", new String[] { "In Progress" }),
                Arguments.of("Resolved", "Closed", new String[] { "In Progress", "Resolved" }),
                Arguments.of("Open", "Cancelled", new String[] {}),
                Arguments.of("In Progress", "Cancelled", new String[] { "In Progress" }));
    }

    static Stream<Arguments> invalidTransitionCases() {
        return Stream.of(
                Arguments.of(new String[] {}, "Resolved", "Open"),
                Arguments.of(new String[] {}, "Closed", "Open"),
                Arguments.of(new String[] { "In Progress" }, "Open", "In Progress"),
                Arguments.of(new String[] { "In Progress" }, "Closed", "In Progress"),
                Arguments.of(new String[] { "In Progress", "Resolved" }, "Cancelled", "Resolved"),
                Arguments.of(new String[] { "In Progress", "Resolved", "Closed" }, "Open", "Closed"),
                Arguments.of(new String[] { "Cancelled" }, "In Progress", "Cancelled"));
    }
}
