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
package com.mytickets.core.services;

import org.apache.commons.lang3.StringUtils;

import com.mytickets.core.domain.TicketPriority;
import com.mytickets.core.domain.TicketStatus;
import com.mytickets.core.domain.ValidationException;

/**
 * Parses API-facing ticket enum values.
 */
final class TicketValueParser {

    private TicketValueParser() {
        // utility
    }

    static TicketPriority parsePriority(String priority) {
        if (StringUtils.isBlank(priority)) {
            throw new ValidationException("priority", "Priority is required");
        }
        try {
            return TicketPriority.fromValue(priority.trim());
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("priority", "Unknown ticket priority: " + priority);
        }
    }

    static TicketStatus parseStatus(String status) {
        if (StringUtils.isBlank(status)) {
            throw new ValidationException("status", "Status is required");
        }
        try {
            return TicketStatus.fromValue(status.trim());
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("status", "Unknown ticket status: " + status);
        }
    }

    static TicketStatus parseOptionalStatusFilter(String status) {
        if (status == null) {
            return null;
        }
        if (StringUtils.isBlank(status)) {
            throw new ValidationException("status", "Invalid status filter value");
        }
        return parseStatus(status);
    }
}
