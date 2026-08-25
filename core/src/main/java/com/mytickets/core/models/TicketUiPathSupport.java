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

import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.settings.SlingSettingsService;

/**
 * Maps authored content paths for ticket UI navigation links.
 *
 * <p>Author uses full repository paths. Publish and Dispatcher use short public paths
 * derived from {@code resource.resolver.mapping} (with a safe fallback when {@code map()}
 * returns the repository path unchanged, for example in {@code data-*} attributes).
 */
final class TicketUiPathSupport {

    static final String CONTENT_SITE_PREFIX = "/content/mytickets";

    private TicketUiPathSupport() {
        // utility
    }

    static String mapPagePath(
            ResourceResolver resourceResolver,
            SlingHttpServletRequest request,
            SlingSettingsService slingSettings,
            String path) {
        if (StringUtils.isBlank(path)) {
            return "";
        }

        String repositoryPath = toRepositoryPageUrl(path);
        if (!repositoryPath.startsWith(CONTENT_SITE_PREFIX)) {
            return repositoryPath;
        }
        if (!isPublish(slingSettings)) {
            return repositoryPath;
        }
        return toExternalPageUrl(resourceResolver, request, repositoryPath);
    }

    static boolean isPublish(SlingSettingsService slingSettings) {
        return slingSettings != null && slingSettings.getRunModes().contains("publish");
    }

    static boolean isAuthor(SlingSettingsService slingSettings) {
        return !isPublish(slingSettings);
    }

    static String toRepositoryPageUrl(String path) {
        if (StringUtils.isBlank(path)) {
            return "";
        }
        if (!path.startsWith("/content")) {
            return path;
        }
        if (path.contains(".") || path.endsWith("/")) {
            return path;
        }
        return path + ".html";
    }

    private static String toExternalPageUrl(
            ResourceResolver resourceResolver,
            SlingHttpServletRequest request,
            String repositoryPath) {
        if (resourceResolver != null && request != null) {
            String mapped = resourceResolver.map(request, repositoryPath);
            if (isMappedExternalUrl(mapped, repositoryPath)) {
                return mapped;
            }

            if (repositoryPath.endsWith(".html")) {
                String pathWithoutExtension = repositoryPath.substring(0, repositoryPath.length() - 5);
                mapped = resourceResolver.map(request, pathWithoutExtension);
                if (isMappedExternalUrl(mapped, pathWithoutExtension)) {
                    return ensureHtmlSuffix(mapped);
                }
            }
        }
        return toShortContentPath(repositoryPath);
    }

    private static boolean isMappedExternalUrl(String mapped, String referencePath) {
        return StringUtils.isNotBlank(mapped) && !StringUtils.equals(mapped, referencePath);
    }

    private static String ensureHtmlSuffix(String mappedPath) {
        if (!mappedPath.contains(".") && !mappedPath.endsWith("/")) {
            return mappedPath + ".html";
        }
        return mappedPath;
    }

    static String toShortContentPath(String repositoryPath) {
        if (repositoryPath.startsWith(CONTENT_SITE_PREFIX)) {
            return repositoryPath.substring(CONTENT_SITE_PREFIX.length());
        }
        return repositoryPath;
    }
}
