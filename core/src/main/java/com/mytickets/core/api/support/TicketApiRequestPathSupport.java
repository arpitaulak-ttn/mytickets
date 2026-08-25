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

import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.request.RequestPathInfo;
import org.apache.sling.api.resource.Resource;

/**
 * Resolves ticket API resource paths for virtual {@code /bin/mytickets} resources.
 */
public final class TicketApiRequestPathSupport {

    private TicketApiRequestPathSupport() {
        // utility
    }

    public static String resolveResourcePath(SlingHttpServletRequest request) {
        RequestPathInfo pathInfo = request.getRequestPathInfo();
        if (pathInfo != null && StringUtils.isNotBlank(pathInfo.getResourcePath())) {
            return pathInfo.getResourcePath();
        }

        Resource resource = request.getResource();
        if (resource != null && StringUtils.isNotBlank(resource.getPath())) {
            return resource.getPath();
        }

        return normalizeRequestUri(request);
    }

    private static String normalizeRequestUri(SlingHttpServletRequest request) {
        String uri = request.getRequestURI();
        if (StringUtils.isBlank(uri)) {
            return null;
        }

        String contextPath = StringUtils.defaultString(request.getContextPath());
        if (StringUtils.isNotBlank(contextPath) && uri.startsWith(contextPath)) {
            uri = uri.substring(contextPath.length());
        }

        int queryIndex = uri.indexOf('?');
        if (queryIndex >= 0) {
            uri = uri.substring(0, queryIndex);
        }
        return uri;
    }
}
