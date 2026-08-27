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

import java.util.Map;
import java.util.Set;

import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.settings.SlingSettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.osgi.framework.Constants;

import com.mytickets.core.testcontext.AppAemContext;
import com.mytickets.core.testcontext.AuthTestSupport;
import com.mytickets.core.testcontext.RepositoryTestSupport;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class TicketListModelTest {

    private final AemContext context = AppAemContext.newAemContext();

    @BeforeEach
    void setUp() throws Exception {
        SlingSettingsService settings = Mockito.mock(SlingSettingsService.class);
        Mockito.when(settings.getRunModes()).thenReturn(Set.of("author"));
        context.registerService(
                SlingSettingsService.class,
                settings,
                Map.of(Constants.SERVICE_RANKING, Integer.MAX_VALUE - 1));
        RepositoryTestSupport.registerKnownUsers(context, "admin", "agent1", "agent2", "agent3", "ticketuser");
        context.registerService(com.mytickets.core.services.UserValidationService.class,
                new com.mytickets.core.services.UserValidationService());
        AuthTestSupport.registerAuthorization(context);
        AuthTestSupport.loginAs(context, "admin");
    }

    @Test
    void exposesAuthorConfiguration() throws Exception {
        context.create().resource("/content/mytickets/tickets",
                "sling:resourceType", "mytickets/components/ticket-list",
                "apiBasePath", "/bin/mytickets/api/tickets",
                "detailPagePath", "/content/mytickets/us/en/tickets/detail",
                "createPagePath", "/content/mytickets/us/en/tickets/create",
                "resultsHeading", "Support tickets",
                "emptyMessage", "Nothing here");

        AuthTestSupport.loginAs(context, "admin");
        Resource resource = context.resourceResolver().getResource("/content/mytickets/tickets");
        TicketListModel model = resource.adaptTo(TicketListModel.class);

        assertEquals("/bin/mytickets/api/tickets", model.getApiBasePath());
        assertEquals("/content/mytickets/us/en/tickets/detail.html", model.getDetailPagePath());
        assertEquals("/content/mytickets/us/en/tickets/create.html", model.getCreatePagePath());
        assertEquals("Support tickets", model.getResultsHeading());
        assertEquals("Nothing here", model.getEmptyMessage());
    }

    @Test
    void usesDefaultsWhenPropertiesMissing() {
        context.create().resource("/content/mytickets/list",
                "sling:resourceType", "mytickets/components/ticket-list");

        TicketListModel model = context.resourceResolver()
                .getResource("/content/mytickets/list")
                .adaptTo(TicketListModel.class);

        assertEquals("/bin/mytickets/api/tickets", model.getApiBasePath());
        assertEquals("Tickets", model.getResultsHeading());
        assertEquals("No tickets found.", model.getEmptyMessage());
    }

    @Test
    void exposesShortPathsOnPublish() {
        SlingSettingsService publishSettings = Mockito.mock(SlingSettingsService.class);
        Mockito.when(publishSettings.getRunModes()).thenReturn(Set.of("publish"));
        context.registerService(
                SlingSettingsService.class,
                publishSettings,
                Map.of(Constants.SERVICE_RANKING, Integer.MAX_VALUE));

        context.create().resource("/content/mytickets/tickets-publish",
                "sling:resourceType", "mytickets/components/ticket-list",
                "detailPagePath", "/content/mytickets/us/en/tickets/detail",
                "createPagePath", "/content/mytickets/us/en/tickets/create");

        TicketListModel model = context.resourceResolver()
                .getResource("/content/mytickets/tickets-publish")
                .adaptTo(TicketListModel.class);

        assertEquals("/us/en/tickets/detail.html", model.getDetailPagePath());
        assertEquals("/us/en/tickets/create.html", model.getCreatePagePath());
    }
}
