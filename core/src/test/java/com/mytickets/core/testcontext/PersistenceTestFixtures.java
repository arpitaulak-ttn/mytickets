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
package com.mytickets.core.testcontext;

import static com.mytickets.core.repository.RepositoryConstants.TICKETS_ROOT;

import java.util.Map;

import com.mytickets.core.repository.CommentRepository;
import com.mytickets.core.repository.JcrCommentRepository;
import com.mytickets.core.repository.JcrTicketRepository;
import com.mytickets.core.repository.TicketRepository;
import com.mytickets.core.services.CommentPersistenceService;
import com.mytickets.core.services.CommentService;
import com.mytickets.core.services.ServiceResourceResolverSupplier;
import com.mytickets.core.services.TicketPersistenceService;
import com.mytickets.core.services.TicketService;
import com.mytickets.core.services.UserValidationService;
import com.mytickets.core.statemachine.TicketStateMachine;

import io.wcm.testing.mock.aem.junit5.AemContext;

/**
 * Shared wiring for persistence and application-layer AEM Mock tests.
 */
public final class PersistenceTestFixtures {

    private PersistenceTestFixtures() {
        // utility
    }

    public static void initRepositoryRoot(AemContext context) {
        if (context.resourceResolver().getResource(TICKETS_ROOT) == null) {
            context.create().resource(TICKETS_ROOT, Map.of("jcr:primaryType", "sling:Folder"));
        }
    }

    public static void registerPersistenceServices(AemContext context) throws Exception {
        initRepositoryRoot(context);
        RepositoryTestSupport.registerKnownUsers(context, "admin", "agent1", "agent2", "agent3", "ticketuser");

        context.registerService(TicketRepository.class, new JcrTicketRepository());
        context.registerService(CommentRepository.class, new JcrCommentRepository());
        context.registerService(UserValidationService.class, new UserValidationService());
        AuthTestSupport.registerAuthorization(context);
        context.registerService(TicketStateMachine.class, new TicketStateMachine());
        context.registerService(ServiceResourceResolverSupplier.class,
                (ServiceResourceResolverSupplier) context::resourceResolver);
    }

    public static TicketPersistenceService ticketPersistenceService(AemContext context) throws Exception {
        registerPersistenceServices(context);
        return context.registerInjectActivateService(new TicketPersistenceService());
    }

    public static CommentPersistenceService commentPersistenceService(AemContext context) throws Exception {
        registerPersistenceServices(context);
        return context.registerInjectActivateService(new CommentPersistenceService());
    }

    public static PersistenceHarness persistenceHarness(AemContext context) throws Exception {
        registerPersistenceServices(context);
        return new PersistenceHarness(
                context.registerInjectActivateService(new TicketPersistenceService()),
                context.registerInjectActivateService(new CommentPersistenceService()));
    }

    public static ApplicationHarness applicationHarness(AemContext context) throws Exception {
        registerPersistenceServices(context);
        return new ApplicationHarness(
                context.registerInjectActivateService(new TicketPersistenceService()),
                context.registerInjectActivateService(new CommentPersistenceService()),
                context.registerInjectActivateService(new TicketService()),
                context.registerInjectActivateService(new CommentService()));
    }

    public static final class PersistenceHarness {

        public final TicketPersistenceService ticketService;
        public final CommentPersistenceService commentService;

        private PersistenceHarness(TicketPersistenceService ticketService,
                CommentPersistenceService commentService) {
            this.ticketService = ticketService;
            this.commentService = commentService;
        }
    }

    public static final class ApplicationHarness {

        public final TicketPersistenceService ticketPersistenceService;
        public final CommentPersistenceService commentPersistenceService;
        public final TicketService ticketService;
        public final CommentService commentService;

        private ApplicationHarness(TicketPersistenceService ticketPersistenceService,
                CommentPersistenceService commentPersistenceService,
                TicketService ticketService,
                CommentService commentService) {
            this.ticketPersistenceService = ticketPersistenceService;
            this.commentPersistenceService = commentPersistenceService;
            this.ticketService = ticketService;
            this.commentService = commentService;
        }
    }
}
