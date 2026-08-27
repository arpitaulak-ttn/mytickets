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

import org.apache.sling.api.resource.ResourceResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.mytickets.core.domain.Comment;
import com.mytickets.core.domain.Ticket;
import com.mytickets.core.domain.TicketNotFoundException;
import com.mytickets.core.domain.UnauthorizedException;
import com.mytickets.core.domain.ValidationException;
import com.mytickets.core.services.dto.CommentListResult;
import com.mytickets.core.services.dto.CreateCommentRequest;
import com.mytickets.core.services.dto.CreateTicketRequest;
import com.mytickets.core.testcontext.AppAemContext;
import com.mytickets.core.testcontext.AuthTestSupport;
import com.mytickets.core.testcontext.PersistenceTestFixtures;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class CommentServiceTest {

    private final AemContext context = AppAemContext.newAemContext();

    private TicketService ticketService;
    private CommentService commentService;
    private ResourceResolver resourceResolver;

    @BeforeEach
    void setUp() throws Exception {
        PersistenceTestFixtures.ApplicationHarness harness = PersistenceTestFixtures.applicationHarness(context);
        ticketService = harness.ticketService;
        commentService = harness.commentService;
        resourceResolver = AuthTestSupport.loginAs(context, "admin");
    }

    private void loginAs(String userId) {
        resourceResolver = AuthTestSupport.loginAs(context, userId);
    }

    @Test
    void createCommentPersistsRequiredFields() throws Exception {
        Ticket ticket = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Title", "Description", "MEDIUM", null));
        loginAs("agent1");

        Comment created = commentService.createComment(resourceResolver, ticket.getId(),
                new CreateCommentRequest("Investigating issue"));

        assertTrue(created.getId().startsWith("comment-"));
        assertEquals(ticket.getId(), created.getTicketId());
        assertEquals("Investigating issue", created.getMessage());
        assertEquals("agent1", created.getCreatedBy());
        assertNotNull(created.getCreatedAt());
    }

    @Test
    void listCommentsReturnsCommentsForTicket() throws Exception {
        Ticket ticket = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Title", "Description", "MEDIUM", null));

        commentService.createComment(resourceResolver, ticket.getId(), new CreateCommentRequest("First"));
        loginAs("agent1");
        commentService.createComment(resourceResolver, ticket.getId(), new CreateCommentRequest("Second"));

        CommentListResult result = commentService.listComments(ticket.getId());

        assertEquals(2, result.getItems().size());
        assertTrue(result.getItems().stream().allMatch(c -> ticket.getId().equals(c.getTicketId())));
    }

    @Test
    void listCommentsThrowsForMissingTicket() {
        assertThrows(TicketNotFoundException.class, () -> commentService.listComments("missing"));
    }

    @Test
    void createCommentThrowsForMissingTicket() {
        assertThrows(TicketNotFoundException.class, () -> commentService.createComment(resourceResolver, "missing",
                new CreateCommentRequest("Message")));
    }

    @Test
    void createCommentRejectsBlankMessage() {
        Ticket ticket = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Title", "Description", "MEDIUM", null));

        ValidationException ex = assertThrows(ValidationException.class, () -> commentService.createComment(
                resourceResolver, ticket.getId(), new CreateCommentRequest(" ")));
        assertEquals("message", ex.getField());
    }

    @Test
    void createCommentRequiresAuthentication() throws Exception {
        Ticket ticket = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Title", "Description", "MEDIUM", null));
        loginAs(null);

        assertThrows(UnauthorizedException.class, () -> commentService.createComment(
                resourceResolver, ticket.getId(), new CreateCommentRequest("Message")));
    }

    @Test
    void commentsPersistAcrossSeparateServiceCalls() {
        Ticket ticket = ticketService.createTicket(resourceResolver, new CreateTicketRequest(
                "Title", "Description", "LOW", null));

        Comment created = commentService.createComment(resourceResolver, ticket.getId(),
                new CreateCommentRequest("Persisted note"));
        CommentListResult loaded = commentService.listComments(ticket.getId());

        assertEquals(1, loaded.getItems().size());
        assertEquals(created.getId(), loaded.getItems().get(0).getId());
        assertEquals("Persisted note", loaded.getItems().get(0).getMessage());
    }
}
