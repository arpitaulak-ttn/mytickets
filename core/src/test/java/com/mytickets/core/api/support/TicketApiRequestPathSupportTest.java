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
package com.mytickets.core.api.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.apache.sling.testing.mock.sling.servlet.MockRequestPathInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.mytickets.core.testcontext.AppAemContext;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class TicketApiRequestPathSupportTest {

    private final AemContext context = AppAemContext.newAemContext();

    @Test
    void resolvesPathFromResourceWhenRequestPathInfoIsBlank() {
        context.create().resource("/bin/mytickets/api/tickets/ticket-123");
        context.request().setResource(context.resourceResolver().getResource("/bin/mytickets/api/tickets/ticket-123"));

        MockRequestPathInfo pathInfo = (MockRequestPathInfo) context.request().getRequestPathInfo();
        pathInfo.setResourcePath(null);

        assertEquals("/bin/mytickets/api/tickets/ticket-123", TicketApiRequestPathSupport.resolveResourcePath(context.request()));
    }
}
