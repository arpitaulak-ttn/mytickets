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
package com.mytickets.core.repository;

/**
 * Internal JCR repository constants. Not exposed through the domain or API layer.
 */
public final class RepositoryConstants {

    public static final String TICKETS_ROOT = "/content/mytickets/tickets";

    public static final String TICKET_RESOURCE_TYPE = "mytickets/ticket";

    public static final String COMMENT_RESOURCE_TYPE = "mytickets/comment";

    public static final String COMMENTS_NODE_NAME = "comments";

    public static final String PN_ID = "id";

    public static final String PN_TITLE = "title";

    public static final String PN_DESCRIPTION = "description";

    public static final String PN_PRIORITY = "priority";

    public static final String PN_STATUS = "status";

    public static final String PN_ASSIGNED_TO = "assignedTo";

    public static final String PN_CREATED_BY = "createdBy";

    public static final String PN_CREATED_AT = "createdAt";

    public static final String PN_UPDATED_AT = "updatedAt";

    public static final String PN_TICKET_ID = "ticketId";

    public static final String PN_MESSAGE = "message";

    private RepositoryConstants() {
        // constants only
    }
}
