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

/**
 * Shared defaults for ticket UI Sling Models (author configuration only).
 */
final class TicketUiConstants {

    static final String DEFAULT_API_BASE_PATH = "/bin/mytickets/api/tickets";

    static final String REDIRECT_LIST = "list";
    static final String REDIRECT_DETAIL = "detail";

    private TicketUiConstants() {
        // constants only
    }
}
