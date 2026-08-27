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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;

import org.apache.sling.api.resource.Resource;
import org.apache.sling.settings.SlingSettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.osgi.framework.Constants;

import com.mytickets.core.security.TicketSecurityConstants;
import com.mytickets.core.testcontext.AppAemContext;
import com.mytickets.core.testcontext.AuthTestSupport;
import com.mytickets.core.testcontext.RepositoryTestSupport;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class TicketDetailModelTest {

    private final AemContext context = AppAemContext.newAemContext();

    @BeforeEach
    void setUp() throws Exception {
        SlingSettingsService settings = Mockito.mock(SlingSettingsService.class);
        Mockito.when(settings.getRunModes()).thenReturn(Set.of("author"));
        context.registerService(
                SlingSettingsService.class,
                settings,
                Map.of(Constants.SERVICE_RANKING, Integer.MAX_VALUE));
        RepositoryTestSupport.registerKnownUsers(context, "admin", "agent1", "agent2", "agent3", "ticketuser");
        context.registerService(com.mytickets.core.services.UserValidationService.class,
                new com.mytickets.core.services.UserValidationService());
        AuthTestSupport.registerAuthorization(context);
    }

    @Test
    void exposesDetailConfiguration() throws Exception {
        context.create().resource("/content/mytickets/detail",
                "sling:resourceType", "mytickets/components/ticket-detail",
                "listPagePath", "/content/mytickets/us/en/tickets");

        AuthTestSupport.loginAs(context, "admin");
        Resource resource = context.resourceResolver().getResource("/content/mytickets/detail");
        context.requestPathInfo().setResourcePath("/content/mytickets/detail");
        context.request().setResource(resource);
        TicketDetailModel model = resource.adaptTo(TicketDetailModel.class);

        assertEquals("/bin/mytickets/api/tickets", model.getApiBasePath());
        assertEquals("/content/mytickets/us/en/tickets.html", model.getListPagePath());
        assertEquals(5, model.getStatusOptions().size());
        assertEquals(TicketSecurityConstants.GRANITE_LOGIN_PATH, model.getLoginPath());
    }
}
