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

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TicketApiPathParserTest {

    @Test
    void parsesCollectionPath() {
        TicketApiPath path = TicketApiPathParser.parse("/bin/mytickets/api/tickets");
        assertEquals(TicketApiPath.Type.COLLECTION, path.getType());
    }

    @Test
    void parsesTicketByIdPath() {
        TicketApiPath path = TicketApiPathParser.parse("/bin/mytickets/api/tickets/ticket-abc");
        assertEquals(TicketApiPath.Type.TICKET_BY_ID, path.getType());
        assertEquals("ticket-abc", path.getTicketId());
    }

    @Test
    void parsesStatusPath() {
        TicketApiPath path = TicketApiPathParser.parse("/bin/mytickets/api/tickets/ticket-abc/status");
        assertEquals(TicketApiPath.Type.STATUS, path.getType());
        assertEquals("ticket-abc", path.getTicketId());
    }

    @Test
    void parsesCommentsPath() {
        TicketApiPath path = TicketApiPathParser.parse("/bin/mytickets/api/tickets/ticket-abc/comments");
        assertEquals(TicketApiPath.Type.COMMENTS, path.getType());
        assertEquals("ticket-abc", path.getTicketId());
    }

    @Test
    void rejectsUnknownSubPath() {
        TicketApiPath path = TicketApiPathParser.parse("/bin/mytickets/api/tickets/ticket-abc/unknown");
        assertEquals(TicketApiPath.Type.NOT_FOUND, path.getType());
    }

    @Test
    void rejectsPathTraversal() {
        TicketApiPath path = TicketApiPathParser.parse("/bin/mytickets/api/tickets/../secrets");
        assertEquals(TicketApiPath.Type.NOT_FOUND, path.getType());
    }
}
