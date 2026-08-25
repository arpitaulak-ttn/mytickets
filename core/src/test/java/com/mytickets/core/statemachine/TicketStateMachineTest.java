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
package com.mytickets.core.statemachine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.mytickets.core.domain.InvalidStatusTransitionException;
import com.mytickets.core.domain.TicketStatus;

class TicketStateMachineTest {

    private TicketStateMachine stateMachine;

    @BeforeEach
    void setUp() {
        stateMachine = new TicketStateMachine();
    }

    @Test
    void openToInProgress_isValid() {
        assertTrue(stateMachine.canTransition(TicketStatus.OPEN, TicketStatus.IN_PROGRESS));
        assertEquals(TicketStatus.IN_PROGRESS,
                stateMachine.transition(TicketStatus.OPEN, TicketStatus.IN_PROGRESS));
    }

    @Test
    void inProgressToResolved_isValid() {
        assertTrue(stateMachine.canTransition(TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED));
        assertEquals(TicketStatus.RESOLVED,
                stateMachine.transition(TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED));
    }

    @Test
    void resolvedToClosed_isValid() {
        assertTrue(stateMachine.canTransition(TicketStatus.RESOLVED, TicketStatus.CLOSED));
        assertEquals(TicketStatus.CLOSED,
                stateMachine.transition(TicketStatus.RESOLVED, TicketStatus.CLOSED));
    }

    @Test
    void openToCancelled_isValid() {
        assertTrue(stateMachine.canTransition(TicketStatus.OPEN, TicketStatus.CANCELLED));
        assertEquals(TicketStatus.CANCELLED,
                stateMachine.transition(TicketStatus.OPEN, TicketStatus.CANCELLED));
    }

    @Test
    void inProgressToCancelled_isValid() {
        assertTrue(stateMachine.canTransition(TicketStatus.IN_PROGRESS, TicketStatus.CANCELLED));
        assertEquals(TicketStatus.CANCELLED,
                stateMachine.transition(TicketStatus.IN_PROGRESS, TicketStatus.CANCELLED));
    }

    @Test
    void openToResolved_isInvalid() {
        assertInvalidTransition(TicketStatus.OPEN, TicketStatus.RESOLVED);
    }

    @Test
    void openToClosed_isInvalid() {
        assertInvalidTransition(TicketStatus.OPEN, TicketStatus.CLOSED);
    }

    @Test
    void inProgressToOpen_isInvalid() {
        assertInvalidTransition(TicketStatus.IN_PROGRESS, TicketStatus.OPEN);
    }

    @Test
    void inProgressToClosed_isInvalid() {
        assertInvalidTransition(TicketStatus.IN_PROGRESS, TicketStatus.CLOSED);
    }

    @Test
    void resolvedToOpen_isInvalid() {
        assertInvalidTransition(TicketStatus.RESOLVED, TicketStatus.OPEN);
    }

    @Test
    void resolvedToInProgress_isInvalid() {
        assertInvalidTransition(TicketStatus.RESOLVED, TicketStatus.IN_PROGRESS);
    }

    @Test
    void resolvedToCancelled_isInvalid() {
        assertInvalidTransition(TicketStatus.RESOLVED, TicketStatus.CANCELLED);
    }

    @ParameterizedTest
    @EnumSource(TicketStatus.class)
    void closedRejectsAllTransitions(TicketStatus targetStatus) {
        assertInvalidTransition(TicketStatus.CLOSED, targetStatus);
    }

    @ParameterizedTest
    @EnumSource(TicketStatus.class)
    void cancelledRejectsAllTransitions(TicketStatus targetStatus) {
        assertInvalidTransition(TicketStatus.CANCELLED, targetStatus);
    }

    @Test
    void sameStatusTransition_isInvalid() {
        assertInvalidTransition(TicketStatus.OPEN, TicketStatus.OPEN);
        assertInvalidTransition(TicketStatus.IN_PROGRESS, TicketStatus.IN_PROGRESS);
        assertInvalidTransition(TicketStatus.RESOLVED, TicketStatus.RESOLVED);
    }

    private void assertInvalidTransition(TicketStatus currentStatus, TicketStatus targetStatus) {
        assertFalse(stateMachine.canTransition(currentStatus, targetStatus));

        InvalidStatusTransitionException exception = assertThrows(
                InvalidStatusTransitionException.class,
                () -> stateMachine.transition(currentStatus, targetStatus));

        assertEquals(InvalidStatusTransitionException.ERROR_CODE, exception.getErrorCode());
        assertEquals(currentStatus, exception.getCurrentStatus());
        assertEquals(targetStatus, exception.getRequestedStatus());
        assertEquals("Ticket cannot transition from " + currentStatus.getValue()
                + " to " + targetStatus.getValue() + ".", exception.getMessage());
    }
}
