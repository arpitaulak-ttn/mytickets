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
package com.mytickets.core.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.mytickets.core.domain.Comment;
import com.mytickets.core.domain.Ticket;
import com.mytickets.core.domain.TicketNotFoundException;
import com.mytickets.core.domain.TicketPriority;
import com.mytickets.core.domain.TicketStatus;
import com.mytickets.core.domain.UserNotFoundException;
import com.mytickets.core.domain.ValidationException;
import com.mytickets.core.services.CommentPersistenceService;
import com.mytickets.core.services.TicketPersistenceService;
import com.mytickets.core.testcontext.AppAemContext;
import com.mytickets.core.testcontext.PersistenceTestFixtures;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

/**
 * Comprehensive persistence-layer tests for tickets and comments.
 */
@ExtendWith(AemContextExtension.class)
class TicketCommentPersistenceLayerTest {

    private final AemContext context = AppAemContext.newAemContext();

    private TicketPersistenceService ticketService;
    private CommentPersistenceService commentService;

    @BeforeEach
    void setUp() throws Exception {
        PersistenceTestFixtures.PersistenceHarness harness = PersistenceTestFixtures.persistenceHarness(context);
        ticketService = harness.ticketService;
        commentService = harness.commentService;
    }

    @Nested
    class TicketPersistence {

        @Test
        void createPersistsAllRequiredFields() {
            Ticket created = ticketService.createTicket(
                    "Broken login",
                    "Users cannot sign in",
                    TicketPriority.HIGH,
                    "admin",
                    "agent1");

            assertNotNull(created.getId());
            assertEquals("Broken login", created.getTitle());
            assertEquals("Users cannot sign in", created.getDescription());
            assertEquals(TicketPriority.HIGH, created.getPriority());
            assertEquals(TicketStatus.OPEN, created.getStatus());
            assertEquals("agent1", created.getAssignedTo());
            assertEquals("admin", created.getCreatedBy());
            assertNotNull(created.getCreatedAt());
            assertNotNull(created.getUpdatedAt());
            assertEquals(created.getCreatedAt(), created.getUpdatedAt());
        }

        @Test
        void createGeneratesServerControlledId() {
            Ticket first = ticketService.createTicket("A", "Desc A", TicketPriority.LOW, "admin", null);
            Ticket second = ticketService.createTicket("B", "Desc B", TicketPriority.LOW, "admin", null);

            assertTrue(first.getId().startsWith("ticket-"));
            assertTrue(second.getId().startsWith("ticket-"));
            assertNotEquals(first.getId(), second.getId());
        }

        @Test
        void retrieveReturnsPersistedTicket() {
            Ticket created = ticketService.createTicket(
                    "Retrieve me", "Description", TicketPriority.MEDIUM, "admin", "agent1");

            Ticket loaded = ticketService.getTicket(created.getId());

            assertEquals(created.getId(), loaded.getId());
            assertEquals("Retrieve me", loaded.getTitle());
            assertEquals("Description", loaded.getDescription());
            assertEquals(TicketPriority.MEDIUM, loaded.getPriority());
            assertEquals(TicketStatus.OPEN, loaded.getStatus());
            assertEquals("agent1", loaded.getAssignedTo());
            assertEquals("admin", loaded.getCreatedBy());
            assertEquals(created.getCreatedAt(), loaded.getCreatedAt());
            assertEquals(created.getUpdatedAt(), loaded.getUpdatedAt());
        }

        @Test
        void updatePersistsFieldChanges() {
            Ticket created = ticketService.createTicket(
                    "Original", "Original desc", TicketPriority.LOW, "admin", "agent1");

            Ticket updated = ticketService.updateTicket(
                    created.getId(),
                    "Updated title",
                    "Updated description",
                    TicketPriority.CRITICAL,
                    null);

            assertEquals("Updated title", updated.getTitle());
            assertEquals("Updated description", updated.getDescription());
            assertEquals(TicketPriority.CRITICAL, updated.getPriority());
            assertNull(updated.getAssignedTo());
            assertEquals(created.getId(), updated.getId());
            assertEquals(created.getCreatedBy(), updated.getCreatedBy());
            assertEquals(created.getCreatedAt(), updated.getCreatedAt());
            assertNotNull(updated.getUpdatedAt());
            assertTrue(Instant.parse(updated.getUpdatedAt()).compareTo(Instant.parse(created.getCreatedAt())) >= 0);

            Ticket reloaded = ticketService.getTicket(created.getId());
            assertEquals("Updated title", reloaded.getTitle());
            assertEquals(TicketPriority.CRITICAL, reloaded.getPriority());
            assertNull(reloaded.getAssignedTo());
        }

        @Test
        void listReturnsAllTickets() {
            ticketService.createTicket("First", "Desc 1", TicketPriority.LOW, "admin", null);
            ticketService.createTicket("Second", "Desc 2", TicketPriority.HIGH, "admin", null);

            List<Ticket> tickets = ticketService.listTickets(null, null);

            assertEquals(2, tickets.size());
        }

        @Test
        void listFiltersByStatus() {
            Ticket open = ticketService.createTicket("Open ticket", "Desc", TicketPriority.LOW, "admin", null);
            Ticket inProgress = ticketService.createTicket("Progress ticket", "Desc", TicketPriority.LOW, "admin", null);
            ticketService.updateTicketStatus(inProgress.getId(), TicketStatus.IN_PROGRESS);

            List<Ticket> openTickets = ticketService.listTickets(TicketStatus.OPEN, null);
            List<Ticket> inProgressTickets = ticketService.listTickets(TicketStatus.IN_PROGRESS, null);

            assertEquals(1, openTickets.size());
            assertEquals(open.getId(), openTickets.get(0).getId());
            assertEquals(1, inProgressTickets.size());
            assertEquals(inProgress.getId(), inProgressTickets.get(0).getId());
        }

        @Test
        void listFiltersByKeywordCaseInsensitively() {
            ticketService.createTicket("Billing issue", "Payment failed", TicketPriority.HIGH, "admin", null);
            ticketService.createTicket("Login issue", "Cannot sign in", TicketPriority.LOW, "admin", null);

            List<Ticket> matches = ticketService.listTickets(null, "BILLING");

            assertEquals(1, matches.size());
            assertEquals("Billing issue", matches.get(0).getTitle());
        }

        @Test
        void createAllowsOptionalAssignedTo() {
            Ticket created = ticketService.createTicket(
                    "No assignee", "Description", TicketPriority.MEDIUM, "admin", null);

            assertNull(created.getAssignedTo());
            assertNull(ticketService.getTicket(created.getId()).getAssignedTo());
        }

        @Test
        void getThrowsForMissingTicket() {
            assertThrows(TicketNotFoundException.class, () -> ticketService.getTicket("missing-ticket"));
        }

        @Test
        void updateThrowsForMissingTicket() {
            assertThrows(TicketNotFoundException.class, () -> ticketService.updateTicket(
                    "missing-ticket", "Title", "Description", TicketPriority.LOW, null));
        }
    }

    @Nested
    class CommentPersistence {

        private Ticket ticket;

        @BeforeEach
        void createParentTicket() {
            ticket = ticketService.createTicket(
                    "Parent ticket", "Parent description", TicketPriority.MEDIUM, "admin", null);
        }

        @Test
        void createPersistsAllRequiredFields() {
            Comment created = commentService.createComment(ticket.getId(), "Investigating issue", "agent1");

            assertNotNull(created.getId());
            assertEquals(ticket.getId(), created.getTicketId());
            assertEquals("Investigating issue", created.getMessage());
            assertEquals("agent1", created.getCreatedBy());
            assertNotNull(created.getCreatedAt());
        }

        @Test
        void createGeneratesServerControlledId() {
            Comment first = commentService.createComment(ticket.getId(), "First", "agent1");
            Comment second = commentService.createComment(ticket.getId(), "Second", "admin");

            assertTrue(first.getId().startsWith("comment-"));
            assertTrue(second.getId().startsWith("comment-"));
            assertNotEquals(first.getId(), second.getId());
        }

        @Test
        void listReturnsCommentsForTicket() {
            commentService.createComment(ticket.getId(), "First comment", "agent1");
            commentService.createComment(ticket.getId(), "Second comment", "admin");

            List<Comment> comments = commentService.listComments(ticket.getId());

            assertEquals(2, comments.size());
            assertTrue(comments.stream().allMatch(c -> ticket.getId().equals(c.getTicketId())));
        }

        @Test
        void listReturnsEmptyWhenTicketHasNoComments() {
            List<Comment> comments = commentService.listComments(ticket.getId());

            assertTrue(comments.isEmpty());
        }

        @Test
        void createFailsWhenTicketMissing() {
            assertThrows(TicketNotFoundException.class,
                    () -> commentService.createComment("missing-ticket", "Message", "agent1"));
        }

        @Test
        void listFailsWhenTicketMissing() {
            assertThrows(TicketNotFoundException.class, () -> commentService.listComments("missing-ticket"));
        }
    }

    @Nested
    class Validation {

        @Test
        void createTicketRejectsBlankTitle() {
            ValidationException ex = assertThrows(ValidationException.class, () -> ticketService.createTicket(
                    " ", "Description", TicketPriority.LOW, "admin", null));
            assertEquals("title", ex.getField());
        }

        @Test
        void createTicketRejectsBlankDescription() {
            ValidationException ex = assertThrows(ValidationException.class, () -> ticketService.createTicket(
                    "Title", " ", TicketPriority.LOW, "admin", null));
            assertEquals("description", ex.getField());
        }

        @Test
        void createTicketRejectsNullPriority() {
            ValidationException ex = assertThrows(ValidationException.class, () -> ticketService.createTicket(
                    "Title", "Description", null, "admin", null));
            assertEquals("priority", ex.getField());
        }

        @Test
        void createTicketRejectsUnknownCreatedBy() {
            assertThrows(UserNotFoundException.class, () -> ticketService.createTicket(
                    "Title", "Description", TicketPriority.LOW, "unknown-user", null));
        }

        @Test
        void createTicketRejectsUnknownAssignedTo() {
            assertThrows(UserNotFoundException.class, () -> ticketService.createTicket(
                    "Title", "Description", TicketPriority.LOW, "admin", "unknown-agent"));
        }

        @Test
        void updateTicketRejectsUnknownAssignedTo() {
            Ticket created = ticketService.createTicket(
                    "Title", "Description", TicketPriority.LOW, "admin", null);

            assertThrows(UserNotFoundException.class, () -> ticketService.updateTicket(
                    created.getId(), "Title", "Description", TicketPriority.LOW, "unknown-agent"));
        }

        @Test
        void createCommentRejectsBlankMessage() {
            Ticket ticket = ticketService.createTicket(
                    "Title", "Description", TicketPriority.LOW, "admin", null);

            ValidationException ex = assertThrows(ValidationException.class,
                    () -> commentService.createComment(ticket.getId(), " ", "agent1"));
            assertEquals("message", ex.getField());
        }

        @Test
        void createCommentRejectsUnknownCreatedBy() {
            Ticket ticket = ticketService.createTicket(
                    "Title", "Description", TicketPriority.LOW, "admin", null);

            assertThrows(UserNotFoundException.class,
                    () -> commentService.createComment(ticket.getId(), "Message", "unknown-user"));
        }
    }

    @Nested
    class SeparateRepositoryAccess {

        @Test
        void ticketPersistsAcrossSeparateServiceCalls() {
            Ticket created = ticketService.createTicket(
                    "Cross-session", "Persistence check", TicketPriority.HIGH, "admin", "agent1");

            Ticket loaded = ticketService.getTicket(created.getId());
            Ticket updated = ticketService.updateTicket(
                    created.getId(), "Cross-session updated", "Updated", TicketPriority.MEDIUM, null);
            List<Ticket> listed = ticketService.listTickets(null, "cross-session");

            assertEquals(created.getId(), loaded.getId());
            assertEquals("Cross-session updated", updated.getTitle());
            assertEquals(1, listed.size());
            assertEquals(created.getId(), listed.get(0).getId());
            assertFalse(listed.get(0).getTitle().contains("Persistence check"));
        }

        @Test
        void commentPersistsAcrossSeparateServiceCalls() {
            Ticket ticket = ticketService.createTicket(
                    "Ticket", "Description", TicketPriority.LOW, "admin", null);

            Comment created = commentService.createComment(ticket.getId(), "Initial note", "agent1");
            List<Comment> afterCreate = commentService.listComments(ticket.getId());

            commentService.createComment(ticket.getId(), "Follow-up note", "admin");
            List<Comment> afterSecond = commentService.listComments(ticket.getId());

            assertEquals(1, afterCreate.size());
            assertEquals(created.getId(), afterCreate.get(0).getId());
            assertEquals(2, afterSecond.size());
            assertTrue(afterSecond.stream().allMatch(c -> ticket.getId().equals(c.getTicketId())));
        }

        @Test
        void commentsForOneTicketDoNotAppearOnAnother() {
            Ticket ticketA = ticketService.createTicket("A", "Desc A", TicketPriority.LOW, "admin", null);
            Ticket ticketB = ticketService.createTicket("B", "Desc B", TicketPriority.LOW, "admin", null);

            commentService.createComment(ticketA.getId(), "Comment on A", "agent1");

            List<Comment> commentsOnB = commentService.listComments(ticketB.getId());

            assertTrue(commentsOnB.isEmpty());
        }
    }
}
