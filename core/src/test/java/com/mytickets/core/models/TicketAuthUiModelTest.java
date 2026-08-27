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
package com.mytickets.core.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.sling.api.resource.Resource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.mytickets.core.security.TicketSecurityConstants;
import com.mytickets.core.testcontext.AppAemContext;
import com.mytickets.core.testcontext.AuthTestSupport;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class TicketAuthUiModelTest {

    private final AemContext context = AppAemContext.newAemContext();

    @Test
    void exposesLogoutPathForAuthenticatedUser() throws Exception {
        context.create().resource("/content/mytickets/tickets",
                "sling:resourceType", "mytickets/components/ticket-list");
        AuthTestSupport.loginAs(context, "agent1");
        context.request().setPathInfo("/content/mytickets/us/en/tickets.html");
        Resource resource = context.resourceResolver().getResource("/content/mytickets/tickets");
        context.request().setResource(resource);

        TicketAuthUiModel model = context.request().adaptTo(TicketAuthUiModel.class);

        assertTrue(model.isAuthenticated());
        assertEquals("agent1", model.getCurrentUserId());
        assertEquals(TicketSecurityConstants.GRANITE_LOGIN_PATH, model.getLoginPath());
        assertEquals(
                TicketSecurityConstants.SLING_LOGOUT_PATH + "?resource=%2Fcontent%2Fmytickets%2Fus%2Fen%2Ftickets.html",
                model.getLogoutPath());
    }

    @Test
    void hidesAuthenticatedStateForAnonymousUser() throws Exception {
        context.create().resource("/content/mytickets/tickets-anon",
                "sling:resourceType", "mytickets/components/ticket-list");
        AuthTestSupport.loginAs(context, null);
        Resource resource = context.resourceResolver().getResource("/content/mytickets/tickets-anon");
        context.request().setResource(resource);

        TicketAuthUiModel model = context.request().adaptTo(TicketAuthUiModel.class);

        assertFalse(model.isAuthenticated());
        assertEquals(TicketSecurityConstants.SLING_LOGOUT_PATH, model.getLogoutPath());
    }
}
