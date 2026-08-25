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
package com.mytickets.core.api;

import org.apache.commons.lang3.StringUtils;

/**
 * Parses request resource paths into ticket API routes.
 */
public final class TicketApiPathParser {

    private TicketApiPathParser() {
        // utility
    }

    public static TicketApiPath parse(String resourcePath) {
        if (StringUtils.isBlank(resourcePath)) {
            return TicketApiPath.notFound();
        }

        String normalized = resourcePath;
        if (normalized.endsWith("/") && normalized.length() > 1) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }

        if (TicketApiConstants.BASE_PATH.equals(normalized)) {
            return TicketApiPath.collection();
        }

        if (!normalized.startsWith(TicketApiConstants.BASE_PATH + "/")) {
            return TicketApiPath.notFound();
        }

        String remainder = normalized.substring(TicketApiConstants.BASE_PATH.length() + 1);
        if (StringUtils.isBlank(remainder) || remainder.contains("..")) {
            return TicketApiPath.notFound();
        }

        String[] segments = remainder.split("/");
        if (segments.length == 1) {
            return validTicketId(segments[0]) ? TicketApiPath.ticketById(segments[0]) : TicketApiPath.notFound();
        }
        if (segments.length == 2 && "status".equals(segments[1])) {
            return validTicketId(segments[0]) ? TicketApiPath.status(segments[0]) : TicketApiPath.notFound();
        }
        if (segments.length == 2 && "comments".equals(segments[1])) {
            return validTicketId(segments[0]) ? TicketApiPath.comments(segments[0]) : TicketApiPath.notFound();
        }

        return TicketApiPath.notFound();
    }

    private static boolean validTicketId(String ticketId) {
        return StringUtils.isNotBlank(ticketId) && !ticketId.contains("/");
    }
}
