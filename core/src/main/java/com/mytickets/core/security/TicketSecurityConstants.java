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
package com.mytickets.core.security;

/**
 * Ticket application security constants.
 */
public final class TicketSecurityConstants {

    public static final String ANONYMOUS_USER_ID = "anonymous";

    public static final String GROUP_USERS = "mytickets-users";

    public static final String GROUP_AGENTS = "mytickets-agents";

    public static final String GROUP_ADMINS = "mytickets-admins";

    public static final String GRANITE_LOGIN_PATH = "/libs/granite/core/content/login.html";

    public static final String SLING_LOGOUT_PATH = "/system/sling/logout.html";

    private TicketSecurityConstants() {
        // constants only
    }
}
