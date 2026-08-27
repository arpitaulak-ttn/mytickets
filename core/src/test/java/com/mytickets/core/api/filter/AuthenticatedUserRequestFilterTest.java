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
package com.mytickets.core.api.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javax.servlet.FilterChain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.mytickets.core.security.RequestAuthenticatedUserSource;
import com.mytickets.core.security.TicketAuthorizationService;
import com.mytickets.core.testcontext.AppAemContext;
import com.mytickets.core.testcontext.AuthTestSupport;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class AuthenticatedUserRequestFilterTest {

    private final AemContext context = AppAemContext.newAemContext();

    private AuthenticatedUserRequestFilter filter;
    private TicketAuthorizationService authorizationService;

    @BeforeEach
    void setUp() throws Exception {
        context.registerService(
                com.mytickets.core.services.UserValidationService.class,
                new com.mytickets.core.services.UserValidationService());
        context.registerService(
                com.mytickets.core.services.ServiceResourceResolverSupplier.class,
                (com.mytickets.core.services.ServiceResourceResolverSupplier) context::resourceResolver);
        AuthTestSupport.registerAuthorization(context);
        context.registerInjectActivateService(new RequestAuthenticatedUserSource());
        filter = context.registerInjectActivateService(new AuthenticatedUserRequestFilter());
        authorizationService = context.getService(TicketAuthorizationService.class);
    }

    @Test
    void bindsRemoteUserForAuthorizationChecks() throws Exception {
        AuthTestSupport.loginAs(context, "agent1");

        filter.doFilter(context.request(), context.response(), (request, response) ->
                assertTrue(authorizationService.canWrite(context.resourceResolver())));
    }

    @Test
    void clearsBoundUserAfterRequest() throws Exception {
        AuthTestSupport.loginAs(context, "agent1");

        filter.doFilter(context.request(), context.response(), (request, response) -> {
            // no-op
        });

        AuthTestSupport.loginAs(context, null);
        assertEquals(false, authorizationService.canWrite(context.resourceResolver()));
    }
}
