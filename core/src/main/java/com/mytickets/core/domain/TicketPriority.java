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
package com.mytickets.core.domain;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Ticket priority values.
 */
public enum TicketPriority {

    LOW("LOW"),
    MEDIUM("MEDIUM"),
    HIGH("HIGH"),
    CRITICAL("CRITICAL");

    private static final Map<String, TicketPriority> BY_VALUE = Arrays.stream(values())
            .collect(Collectors.toMap(TicketPriority::getValue, Function.identity()));

    private final String value;

    TicketPriority(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static TicketPriority fromValue(String value) {
        TicketPriority priority = BY_VALUE.get(value);
        if (priority == null) {
            throw new IllegalArgumentException("Unknown ticket priority: " + value);
        }
        return priority;
    }
}
