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

import java.nio.charset.StandardCharsets;

import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.SlingHttpServletRequest;

import com.mytickets.core.security.TicketSecurityConstants;

/**
 * Shared helpers for ticket UI authentication links.
 */
final class TicketAuthUiSupport {

    private TicketAuthUiSupport() {
        // utility
    }

    static boolean isAuthenticated(String userId) {
        return StringUtils.isNotBlank(userId)
                && !TicketSecurityConstants.ANONYMOUS_USER_ID.equals(userId);
    }

    static String buildLogoutPath(SlingHttpServletRequest request) {
        if (request == null) {
            return TicketSecurityConstants.SLING_LOGOUT_PATH;
        }
        String resource = request.getRequestURI();
        if (StringUtils.isNotBlank(request.getQueryString())) {
            resource = resource + "?" + request.getQueryString();
        }
        return buildLogoutPath(resource);
    }

    static String buildLogoutPath(String redirectResource) {
        if (StringUtils.isBlank(redirectResource) || "/".equals(redirectResource)) {
            return TicketSecurityConstants.SLING_LOGOUT_PATH;
        }
        return TicketSecurityConstants.SLING_LOGOUT_PATH
                + "?resource="
                + java.net.URLEncoder.encode(redirectResource, StandardCharsets.UTF_8);
    }
}
