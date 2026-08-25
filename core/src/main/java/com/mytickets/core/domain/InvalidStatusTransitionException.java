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

/**
 * Thrown when a requested ticket status transition is not permitted.
 */
public class InvalidStatusTransitionException extends RuntimeException {

    public static final String ERROR_CODE = "INVALID_STATUS_TRANSITION";

    private final TicketStatus currentStatus;
    private final TicketStatus requestedStatus;

    public InvalidStatusTransitionException(TicketStatus currentStatus, TicketStatus requestedStatus) {
        super("Ticket cannot transition from " + currentStatus.getValue() + " to " + requestedStatus.getValue() + ".");
        this.currentStatus = currentStatus;
        this.requestedStatus = requestedStatus;
    }

    public String getErrorCode() {
        return ERROR_CODE;
    }

    public TicketStatus getCurrentStatus() {
        return currentStatus;
    }

    public TicketStatus getRequestedStatus() {
        return requestedStatus;
    }
}
