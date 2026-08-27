/*
 *  Copyright 2026 My Ticket System
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package com.mytickets.core.security;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import javax.jcr.RepositoryException;

import org.apache.commons.lang3.StringUtils;
import org.apache.jackrabbit.api.security.user.Authorizable;
import org.apache.jackrabbit.api.security.user.Group;
import org.apache.jackrabbit.api.security.user.UserManager;
import org.apache.sling.api.resource.LoginException;
import org.apache.sling.api.resource.ResourceResolver;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.annotations.ReferencePolicy;

import com.mytickets.core.domain.ForbiddenException;
import com.mytickets.core.domain.UnauthorizedException;
import com.mytickets.core.domain.ValidationException;
import com.mytickets.core.models.AssigneeOption;
import com.mytickets.core.services.ServiceResourceResolverSupplier;
import com.mytickets.core.services.UserValidationService;

/**
 * Authoritative ticket application authorization using AEM groups and the authenticated session user.
 */
@Component(service = TicketAuthorizationService.class)
public class TicketAuthorizationService {

    @Reference
    private UserValidationService userValidationService;

    @Reference
    private ServiceResourceResolverSupplier serviceResourceResolverSupplier;

    @Reference(
            service = AuthenticatedUserSource.class,
            cardinality = ReferenceCardinality.OPTIONAL,
            policy = ReferencePolicy.DYNAMIC)
    private volatile AuthenticatedUserSource authenticatedUserSource;

    public boolean isAnonymous(ResourceResolver resourceResolver) {
        return isAnonymousUser(resolveUserId(resourceResolver));
    }

    public String getAuthenticatedUserId(ResourceResolver resourceResolver) {
        if (isAnonymous(resourceResolver)) {
            throw new UnauthorizedException("Authentication required");
        }
        return resolveUserId(resourceResolver);
    }

    public void requireTicketUser(ResourceResolver resourceResolver) {
        getAuthenticatedUserId(resourceResolver);
        if (!isCurrentMember(resourceResolver, TicketSecurityConstants.GROUP_USERS)) {
            throw new ForbiddenException("Ticket system access is required");
        }
    }

    public void requireAgent(ResourceResolver resourceResolver) {
        requireTicketUser(resourceResolver);
        if (!canWrite(resourceResolver)) {
            throw new ForbiddenException("Agent access is required");
        }
    }

    public boolean canRead(ResourceResolver resourceResolver) {
        return canRead(resourceResolver, null);
    }

    public boolean canRead(ResourceResolver resourceResolver, String authenticatedUserId) {
        String userId = resolveUserId(resourceResolver, authenticatedUserId);
        return !isAnonymousUser(userId)
                && isMember(resourceResolver, userId, TicketSecurityConstants.GROUP_USERS);
    }

    public boolean canWrite(ResourceResolver resourceResolver) {
        return canWrite(resourceResolver, null);
    }

    public boolean canWrite(ResourceResolver resourceResolver, String authenticatedUserId) {
        String userId = resolveUserId(resourceResolver, authenticatedUserId);
        return !isAnonymousUser(userId)
                && (isMember(resourceResolver, userId, TicketSecurityConstants.GROUP_AGENTS)
                        || isMember(resourceResolver, userId, TicketSecurityConstants.GROUP_ADMINS));
    }

    public void validateAssignee(ResourceResolver resourceResolver, String assigneeUserId) {
        if (StringUtils.isBlank(assigneeUserId)) {
            return;
        }
        try (ResourceResolver serviceResolver = openServiceResourceResolver()) {
            userValidationService.requireExistingUser(serviceResolver, "assignedTo", assigneeUserId);
            if (!isMember(serviceResolver, assigneeUserId, TicketSecurityConstants.GROUP_AGENTS)
                    && !isMember(serviceResolver, assigneeUserId, TicketSecurityConstants.GROUP_ADMINS)) {
                throw new ValidationException("assignedTo", "Assignee must be a ticket agent");
            }
        } catch (LoginException e) {
            throw new IllegalStateException("Failed to validate assignee", e);
        }
    }

    public List<AssigneeOption> listAgentAssigneeOptions(ResourceResolver resourceResolver) {
        try (ResourceResolver serviceResolver = openServiceResourceResolver()) {
            return listAgentAssigneeOptionsInternal(serviceResolver);
        } catch (LoginException e) {
            throw new IllegalStateException("Failed to load agent assignee options", e);
        }
    }

    private List<AssigneeOption> listAgentAssigneeOptionsInternal(ResourceResolver serviceResolver) {
        List<AssigneeOption> options = new ArrayList<>();
        UserManager userManager = serviceResolver.adaptTo(UserManager.class);
        if (userManager == null) {
            return options;
        }
        try {
            Authorizable agentsGroup = userManager.getAuthorizable(TicketSecurityConstants.GROUP_AGENTS);
            if (agentsGroup == null || !(agentsGroup instanceof Group)) {
                return options;
            }
            Set<String> seenUserIds = new HashSet<>();
            collectAssigneeUsers((Group) agentsGroup, options, seenUserIds);
        } catch (RepositoryException e) {
            throw new IllegalStateException("Failed to load agent assignee options", e);
        }
        options.sort((left, right) -> left.getUserId().compareToIgnoreCase(right.getUserId()));
        return options;
    }

    private void collectAssigneeUsers(Group group, List<AssigneeOption> options, Set<String> seenUserIds)
            throws RepositoryException {
        Iterator<Authorizable> members = group.getMembers();
        while (members.hasNext()) {
            Authorizable member = members.next();
            if (member == null) {
                continue;
            }
            if (member.isGroup()) {
                collectAssigneeUsers((Group) member, options, seenUserIds);
                continue;
            }
            String userId = member.getID();
            if (StringUtils.isNotBlank(userId) && seenUserIds.add(userId)) {
                options.add(new AssigneeOption(userId, formatAssigneeLabel(userId)));
            }
        }
    }

    private ResourceResolver openServiceResourceResolver() throws LoginException {
        if (serviceResourceResolverSupplier == null) {
            throw new IllegalStateException("Service resource resolver supplier is not available");
        }
        return serviceResourceResolverSupplier.getServiceResourceResolver();
    }

    private boolean isCurrentMember(ResourceResolver resourceResolver, String groupId) {
        return isMember(resourceResolver, resolveUserId(resourceResolver, null), groupId);
    }

    private String resolveUserId(ResourceResolver resourceResolver) {
        return resolveUserId(resourceResolver, null);
    }

    private String resolveUserId(ResourceResolver resourceResolver, String authenticatedUserId) {
        if (StringUtils.isNotBlank(authenticatedUserId)) {
            return authenticatedUserId;
        }
        AuthenticatedUserSource source = authenticatedUserSource;
        if (source != null) {
            Optional<String> override = source.getAuthenticatedUserId();
            if (override.isPresent() && StringUtils.isNotBlank(override.get())) {
                return override.get();
            }
        }
        return resourceResolver.getUserID();
    }

    private static boolean isAnonymousUser(String userId) {
        return StringUtils.isBlank(userId) || TicketSecurityConstants.ANONYMOUS_USER_ID.equals(userId);
    }

    private boolean isMember(ResourceResolver resourceResolver, String userId, String groupId) {
        if (StringUtils.isBlank(userId) || StringUtils.isBlank(groupId)) {
            return false;
        }
        UserManager userManager = resourceResolver.adaptTo(UserManager.class);
        if (userManager == null) {
            return false;
        }
        try {
            Authorizable authorizable = userManager.getAuthorizable(userId);
            Authorizable group = userManager.getAuthorizable(groupId);
            if (authorizable == null || group == null || !(group instanceof Group)) {
                return false;
            }
            return ((Group) group).isMember(authorizable);
        } catch (RepositoryException e) {
            throw new IllegalStateException("Failed to evaluate group membership for " + userId, e);
        }
    }

    private static String formatAssigneeLabel(String userId) {
        if (userId.startsWith("agent") && userId.length() > 5) {
            return "Agent " + userId.substring(5);
        }
        return userId;
    }
}
