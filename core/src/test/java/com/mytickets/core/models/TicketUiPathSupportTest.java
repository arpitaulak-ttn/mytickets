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

import java.util.Set;

import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.settings.SlingSettingsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;

import com.mytickets.core.testcontext.AppAemContext;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class TicketUiPathSupportTest {

    private final AemContext context = AppAemContext.newAemContext();

    @Test
    void returnsRepositoryPathOnAuthor() {
        ResourceResolver resolver = context.resourceResolver();
        SlingSettingsService settings = runModeSettings("author");
        String path = "/content/mytickets/us/en/tickets/detail";

        assertEquals(
                "/content/mytickets/us/en/tickets/detail.html",
                TicketUiPathSupport.mapPagePath(resolver, context.request(), settings, path));
    }

    @Test
    void returnsShortPathOnPublishWhenResolverDoesNotMap() {
        ResourceResolver resolver = context.resourceResolver();
        SlingSettingsService settings = runModeSettings("publish");
        String path = "/content/mytickets/us/en/tickets/detail";

        assertEquals(
                "/us/en/tickets/detail.html",
                TicketUiPathSupport.mapPagePath(resolver, context.request(), settings, path));
    }

    @Test
    void returnsRepositoryPathWhenRequestIsUnavailable() {
        SlingSettingsService settings = runModeSettings("publish");
        String path = "/content/mytickets/us/en/tickets/detail";

        assertEquals(
                "/us/en/tickets/detail.html",
                TicketUiPathSupport.mapPagePath(context.resourceResolver(), null, settings, path));
    }

    @Test
    void treatsMissingRunModeServiceAsAuthor() {
        assertTrue(TicketUiPathSupport.isAuthor(null));
        assertEquals(
                "/content/mytickets/us/en/tickets.html",
                TicketUiPathSupport.mapPagePath(
                        context.resourceResolver(), context.request(), null, "/content/mytickets/us/en/tickets"));
    }

    @Test
    void preservesExistingExtension() {
        assertEquals(
                "/content/mytickets/us/en/tickets/detail.html",
                TicketUiPathSupport.toRepositoryPageUrl("/content/mytickets/us/en/tickets/detail.html"));
    }

    @Test
    void returnsEmptyForBlankPath() {
        SlingSettingsService settings = runModeSettings("publish");
        assertEquals("", TicketUiPathSupport.mapPagePath(null, null, settings, ""));
        assertEquals("", TicketUiPathSupport.mapPagePath(null, null, settings, "   "));
    }

    private static SlingSettingsService runModeSettings(String runMode) {
        SlingSettingsService settings = Mockito.mock(SlingSettingsService.class);
        Mockito.when(settings.getRunModes()).thenReturn(Set.of(runMode));
        return settings;
    }
}
