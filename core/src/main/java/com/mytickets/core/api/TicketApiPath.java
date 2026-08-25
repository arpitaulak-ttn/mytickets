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

/**
 * Parsed route for a ticket API request.
 */
public final class TicketApiPath {

    public enum Type {
        COLLECTION,
        TICKET_BY_ID,
        STATUS,
        COMMENTS,
        NOT_FOUND
    }

    private final Type type;
    private final String ticketId;

    private TicketApiPath(Type type, String ticketId) {
        this.type = type;
        this.ticketId = ticketId;
    }

    public static TicketApiPath collection() {
        return new TicketApiPath(Type.COLLECTION, null);
    }

    public static TicketApiPath ticketById(String ticketId) {
        return new TicketApiPath(Type.TICKET_BY_ID, ticketId);
    }

    public static TicketApiPath status(String ticketId) {
        return new TicketApiPath(Type.STATUS, ticketId);
    }

    public static TicketApiPath comments(String ticketId) {
        return new TicketApiPath(Type.COMMENTS, ticketId);
    }

    public static TicketApiPath notFound() {
        return new TicketApiPath(Type.NOT_FOUND, null);
    }

    public Type getType() {
        return type;
    }

    public String getTicketId() {
        return ticketId;
    }
}
