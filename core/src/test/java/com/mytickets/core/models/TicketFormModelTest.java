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

import java.util.Map;
import java.util.Set;

import org.apache.sling.settings.SlingSettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.osgi.framework.Constants;

import com.mytickets.core.testcontext.AppAemContext;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class TicketFormModelTest {

    private final AemContext context = AppAemContext.newAemContext();

    @BeforeEach
    void registerAuthorRunMode() {
        SlingSettingsService settings = Mockito.mock(SlingSettingsService.class);
        Mockito.when(settings.getRunModes()).thenReturn(Set.of("author"));
        context.registerService(
                SlingSettingsService.class,
                settings,
                Map.of(Constants.SERVICE_RANKING, Integer.MAX_VALUE));
    }

    @Test
    void exposesFormConfiguration() {
        context.create().resource("/content/mytickets/create",
                "sling:resourceType", "mytickets/components/ticket-form",
                "listPagePath", "/content/mytickets/us/en/tickets",
                "detailPagePath", "/content/mytickets/us/en/tickets/detail",
                "defaultCreatedBy", "agent1",
                "successRedirectTarget", "list");

        TicketFormModel model = context.resourceResolver()
                .getResource("/content/mytickets/create")
                .adaptTo(TicketFormModel.class);

        assertEquals("/content/mytickets/us/en/tickets.html", model.getListPagePath());
        assertEquals("/content/mytickets/us/en/tickets/detail.html", model.getDetailPagePath());
        assertEquals("agent1", model.getDefaultCreatedBy());
        assertFalse(model.isRedirectToDetail());
        assertEquals(3, model.getAssigneeOptions().size());
    }

    @Test
    void defaultsRedirectToDetail() {
        context.create().resource("/content/mytickets/create-default",
                "sling:resourceType", "mytickets/components/ticket-form");

        TicketFormModel model = context.resourceResolver()
                .getResource("/content/mytickets/create-default")
                .adaptTo(TicketFormModel.class);

        assertTrue(model.isRedirectToDetail());
        assertEquals("admin", model.getDefaultCreatedBy());
    }
}
