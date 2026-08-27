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
package com.mytickets.core.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.mytickets.core.models.AssigneeOption;
import com.mytickets.core.testcontext.AppAemContext;
import com.mytickets.core.testcontext.AuthTestSupport;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith(AemContextExtension.class)
class TicketAuthorizationServiceTest {

    private final AemContext context = AppAemContext.newAemContext();

    private TicketAuthorizationService authorizationService;

    @BeforeEach
    void setUp() throws Exception {
        context.registerService(
                com.mytickets.core.services.UserValidationService.class,
                new com.mytickets.core.services.UserValidationService());
        AuthTestSupport.registerAuthorization(context);
        authorizationService = context.getService(TicketAuthorizationService.class);
    }

    @Test
    void listsAllAgentAssigneesForAnyAuthenticatedAgent() {
        AuthTestSupport.loginAs(context, "agent3");

        List<AssigneeOption> options = authorizationService.listAgentAssigneeOptions(context.resourceResolver());
        Set<String> userIds = options.stream().map(AssigneeOption::getUserId).collect(Collectors.toSet());

        assertEquals(4, options.size());
        assertTrue(userIds.containsAll(Set.of("admin", "agent1", "agent2", "agent3")));
    }
}
