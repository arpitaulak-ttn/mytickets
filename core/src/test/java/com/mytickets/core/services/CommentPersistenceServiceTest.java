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

import java.util.List;
import java.util.Map;

import org.apache.sling.api.resource.LoginException;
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
import com.mytickets.core.repository.CommentRepository;
import com.mytickets.core.repository.JcrCommentRepository;
import com.mytickets.core.repository.JcrTicketRepository;
import com.mytickets.core.repository.TicketRepository;
import com.mytickets.core.testcontext.AppAemContext;
import com.mytickets.core.testcontext.RepositoryTestSupport;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class CommentPersistenceServiceTest {

    private final AemContext context = AppAemContext.newAemContext();

    private CommentPersistenceService commentPersistenceService;

    @BeforeEach
    void setUp() throws Exception {
        context.create().resource(TICKETS_ROOT, Map.of("jcr:primaryType", "sling:Folder"));
        RepositoryTestSupport.registerKnownUsers(context, "admin", "agent1");

        context.registerService(TicketRepository.class, new JcrTicketRepository());
        context.registerService(CommentRepository.class, new JcrCommentRepository());
        context.registerService(UserValidationService.class, new UserValidationService());
        context.registerService(ServiceResourceResolverSupplier.class, (ServiceResourceResolverSupplier) () ->
                context.resourceResolver());
        commentPersistenceService = context.registerInjectActivateService(new CommentPersistenceService());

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
        new JcrTicketRepository().create(resolver, ticket);
        resolver.commit();
    }

    @Test
    void createCommentPersistsUnderTicket() throws LoginException, PersistenceException {
        Comment comment = commentPersistenceService.createComment("ticket-1", "Investigating issue", "agent1");

        assertNotNull(comment.getId());
        assertEquals("ticket-1", comment.getTicketId());
        assertNotNull(comment.getCreatedAt());

        List<Comment> comments = commentPersistenceService.listComments("ticket-1");
        assertEquals(1, comments.size());
    }

    @Test
    void createCommentFailsWhenTicketMissing() {
        assertThrows(TicketNotFoundException.class,
                () -> commentPersistenceService.createComment("missing", "Message", "agent1"));
    }
}
