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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.mytickets.core.domain.Comment;
import com.mytickets.core.domain.Ticket;
import com.mytickets.core.domain.TicketNotFoundException;
import com.mytickets.core.domain.UserNotFoundException;
import com.mytickets.core.domain.ValidationException;
import com.mytickets.core.services.dto.CommentListResult;
import com.mytickets.core.services.dto.CreateCommentRequest;
import com.mytickets.core.services.dto.CreateTicketRequest;
import com.mytickets.core.testcontext.AppAemContext;
import com.mytickets.core.testcontext.PersistenceTestFixtures;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

/**
 * Behavior-focused tests for {@link CommentService}.
 */
@ExtendWith(AemContextExtension.class)
class CommentServiceBehaviorTest {

    private final AemContext context = AppAemContext.newAemContext();

    private TicketService ticketService;
    private CommentService commentService;

    @BeforeEach
    void setUp() throws Exception {
        PersistenceTestFixtures.ApplicationHarness harness = PersistenceTestFixtures.applicationHarness(context);
        ticketService = harness.ticketService;
        commentService = harness.commentService;
    }

    @Nested
    @DisplayName("Comment creation")
    class CommentCreation {

        @Test
        void createsCommentLinkedToTicket() {
            Ticket ticket = ticketService.createTicket(new CreateTicketRequest(
                    "Title", "Description", "MEDIUM", "admin", null));

            Comment created = commentService.createComment(ticket.getId(),
                    new CreateCommentRequest("The issue has been reproduced.", "agent1"));

            assertTrue(created.getId().startsWith("comment-"));
            assertEquals(ticket.getId(), created.getTicketId());
            assertEquals("The issue has been reproduced.", created.getMessage());
            assertEquals("agent1", created.getCreatedBy());
            assertNotNull(created.getCreatedAt());

            CommentListResult listed = commentService.listComments(ticket.getId());
            assertEquals(1, listed.getItems().size());
            assertEquals(created.getId(), listed.getItems().get(0).getId());
        }

        @Test
        void rejectsMissingMessage() {
            Ticket ticket = ticketService.createTicket(new CreateTicketRequest(
                    "Title", "Description", "MEDIUM", "admin", null));

            ValidationException ex = assertThrows(ValidationException.class, () -> commentService.createComment(
                    ticket.getId(), new CreateCommentRequest(" ", "agent1")));
            assertEquals("message", ex.getField());
            assertTrue(commentService.listComments(ticket.getId()).getItems().isEmpty());
        }

        @Test
        void rejectsInvalidCreatedBy() {
            Ticket ticket = ticketService.createTicket(new CreateTicketRequest(
                    "Title", "Description", "MEDIUM", "admin", null));

            assertThrows(UserNotFoundException.class, () -> commentService.createComment(
                    ticket.getId(), new CreateCommentRequest("Valid message", "unknown-user")));
            assertTrue(commentService.listComments(ticket.getId()).getItems().isEmpty());
        }

        @Test
        void rejectsCommentOnNonexistentTicket() {
            assertThrows(TicketNotFoundException.class, () -> commentService.createComment(
                    "missing-ticket-id", new CreateCommentRequest("Message", "agent1")));
        }
    }
}
