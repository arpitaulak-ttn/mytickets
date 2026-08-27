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

import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import javax.jcr.RepositoryException;

import org.apache.commons.lang3.StringUtils;
import org.apache.jackrabbit.api.security.user.Authorizable;
import org.apache.jackrabbit.api.security.user.Group;
import org.apache.jackrabbit.api.security.user.UserManager;
import org.apache.sling.api.resource.ResourceResolver;
import org.osgi.framework.Constants;

import com.mytickets.core.security.AuthenticatedUserSource;
import com.mytickets.core.security.TicketAuthorizationService;
import com.mytickets.core.security.TicketSecurityConstants;
import com.mytickets.core.services.ServiceResourceResolverSupplier;

import io.wcm.testing.mock.aem.junit5.AemContext;

/**
 * Test helpers for ticket authorization.
 */
public final class AuthTestSupport {

    private AuthTestSupport() {
        // utility
    }

    public static void registerAuthorization(AemContext context) throws Exception {
        registerAuthorization(context, Map.of(
                "admin", Set.of(
                        TicketSecurityConstants.GROUP_USERS,
                        TicketSecurityConstants.GROUP_AGENTS,
                        TicketSecurityConstants.GROUP_ADMINS),
                "agent1", Set.of(
                        TicketSecurityConstants.GROUP_USERS,
                        TicketSecurityConstants.GROUP_AGENTS),
                "agent2", Set.of(
                        TicketSecurityConstants.GROUP_USERS,
                        TicketSecurityConstants.GROUP_AGENTS),
                "agent3", Set.of(
                        TicketSecurityConstants.GROUP_USERS,
                        TicketSecurityConstants.GROUP_AGENTS),
                "ticketuser", Set.of(TicketSecurityConstants.GROUP_USERS)));
    }

    public static void registerAuthorization(AemContext context, Map<String, Set<String>> memberships)
            throws RepositoryException {
        UserManager userManager = mock(UserManager.class);
        Map<String, Authorizable> users = new HashMap<>();
        Map<String, Group> groups = new HashMap<>();

        for (String groupId : Arrays.asList(
                TicketSecurityConstants.GROUP_USERS,
                TicketSecurityConstants.GROUP_AGENTS,
                TicketSecurityConstants.GROUP_ADMINS)) {
            Group group = mock(Group.class);
            groups.put(groupId, group);
            lenient().when(userManager.getAuthorizable(groupId)).thenReturn(group);
        }

        for (Map.Entry<String, Set<String>> entry : memberships.entrySet()) {
            Authorizable user = mock(Authorizable.class);
            lenient().when(user.isGroup()).thenReturn(false);
            lenient().when(user.getID()).thenReturn(entry.getKey());
            users.put(entry.getKey(), user);
            lenient().when(userManager.getAuthorizable(entry.getKey())).thenReturn(user);
        }

        lenient().when(userManager.getAuthorizable("unknown-user")).thenReturn(null);
        lenient().when(userManager.getAuthorizable("unknown-agent")).thenReturn(null);

        for (Map.Entry<String, Set<String>> entry : memberships.entrySet()) {
            Authorizable user = users.get(entry.getKey());
            for (Map.Entry<String, Group> groupEntry : groups.entrySet()) {
                boolean member = entry.getValue().contains(groupEntry.getKey());
                lenient().when(groupEntry.getValue().isMember(user)).thenReturn(member);
            }
        }

        Group agentsGroup = groups.get(TicketSecurityConstants.GROUP_AGENTS);
        lenient().when(agentsGroup.getMembers()).thenAnswer(invocation -> {
            Set<Authorizable> agentUsers = new HashSet<>();
            for (Map.Entry<String, Set<String>> entry : memberships.entrySet()) {
                if (entry.getValue().contains(TicketSecurityConstants.GROUP_AGENTS)) {
                    agentUsers.add(users.get(entry.getKey()));
                }
            }
            return agentUsers.iterator();
        });

        context.registerAdapter(ResourceResolver.class, UserManager.class, userManager);
        context.registerService(
                ServiceResourceResolverSupplier.class,
                (ServiceResourceResolverSupplier) context::resourceResolver);
        context.registerService(
                AuthenticatedUserSource.class,
                (AuthenticatedUserSource) () -> {
                    String remoteUser = context.request().getRemoteUser();
                    return StringUtils.isBlank(remoteUser) ? Optional.empty() : Optional.of(remoteUser);
                },
                Map.of(Constants.SERVICE_RANKING, Integer.MAX_VALUE));
        context.registerInjectActivateService(new TicketAuthorizationService());
    }

    public static ResourceResolver loginAs(AemContext context, String userId) {
        context.request().setRemoteUser(userId);
        return context.resourceResolver();
    }
}
