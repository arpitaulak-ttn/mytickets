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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.apache.sling.api.resource.PersistenceException;
import org.apache.sling.api.resource.ResourceResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.mytickets.core.domain.Comment;
import com.mytickets.core.domain.Ticket;
import com.mytickets.core.domain.TicketNotFoundException;
import com.mytickets.core.domain.TicketPriority;
import com.mytickets.core.domain.TicketStatus;
import com.mytickets.core.testcontext.AppAemContext;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class JcrCommentRepositoryPersistenceTest {

    private final AemContext context = AppAemContext.newAemContext();

    private JcrTicketRepository ticketRepository;
    private JcrCommentRepository commentRepository;

    @BeforeEach
    void setUp() throws PersistenceException {
        ticketRepository = new JcrTicketRepository();
        commentRepository = new JcrCommentRepository();
        context.create().resource(TICKETS_ROOT, Map.of("jcr:primaryType", "sling:Folder"));

        Ticket ticket = Ticket.builder()
                .id("ticket-1")
                .title("Title")
                .description("Description")
                .priority(TicketPriority.MEDIUM)
                .status(TicketStatus.OPEN)
                .createdBy("admin")
                .createdAt("2026-08-24T10:00:00Z")
                .updatedAt("2026-08-24T10:00:00Z")
                .build();
        ResourceResolver resolver = context.resourceResolver();
        ticketRepository.create(resolver, ticket);
        resolver.commit();
    }

    @Test
    void findByTicketIdReturnsEmptyForMissingTicket() {
        List<Comment> comments = commentRepository.findByTicketId(context.resourceResolver(), "missing-ticket");

        assertTrue(comments.isEmpty());
    }

    @Test
    void findByTicketIdReturnsEmptyWhenNoCommentsExist() {
        List<Comment> comments = commentRepository.findByTicketId(context.resourceResolver(), "ticket-1");

        assertTrue(comments.isEmpty());
    }

    @Test
    void createPersistsAllCommentProperties() throws PersistenceException {
        Comment comment = new Comment(
                "comment-abc",
                "ticket-1",
                "Message body",
                "agent1",
                "2026-08-24T10:30:00Z");

        ResourceResolver resolver = context.resourceResolver();
        commentRepository.create(resolver, comment);
        resolver.commit();

        Comment loaded = commentRepository.findByTicketId(resolver, "ticket-1").get(0);
        assertEquals("comment-abc", loaded.getId());
        assertEquals("ticket-1", loaded.getTicketId());
        assertEquals("Message body", loaded.getMessage());
        assertEquals("agent1", loaded.getCreatedBy());
        assertEquals("2026-08-24T10:30:00Z", loaded.getCreatedAt());
    }

    @Test
    void createFailsForInvalidTicketRelationship() {
        Comment orphan = new Comment("comment-orphan", "missing-ticket", "Message", "agent1", "2026-08-24T10:30:00Z");

        assertThrows(TicketNotFoundException.class,
                () -> commentRepository.create(context.resourceResolver(), orphan));
    }

    @Test
    void commentSurvivesSeparateResolverAccess() throws PersistenceException {
        Comment comment = new Comment("comment-separate", "ticket-1", "Persisted", "agent1", "2026-08-24T10:30:00Z");

        ResourceResolver writeResolver = context.resourceResolver();
        commentRepository.create(writeResolver, comment);
        writeResolver.commit();

        ResourceResolver readResolver = context.resourceResolver();
        List<Comment> loaded = commentRepository.findByTicketId(readResolver, "ticket-1");

        assertEquals(1, loaded.size());
        assertEquals("comment-separate", loaded.get(0).getId());
        assertEquals("ticket-1", loaded.get(0).getTicketId());
    }
}
