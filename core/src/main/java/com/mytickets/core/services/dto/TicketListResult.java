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
package com.mytickets.core.services.dto;

import java.util.Collections;
import java.util.List;

import com.mytickets.core.domain.Ticket;

/**
 * Result of a ticket list/search operation.
 */
public final class TicketListResult {

    private final List<Ticket> items;

    public TicketListResult(List<Ticket> items) {
        this.items = Collections.unmodifiableList(items);
    }

    public List<Ticket> getItems() {
        return items;
    }
}
