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

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.osgi.service.component.annotations.Component;

import com.mytickets.core.domain.InvalidStatusTransitionException;
import com.mytickets.core.domain.TicketStatus;

/**
 * Enforces the ticket status lifecycle. Valid transitions:
 * <ul>
 *   <li>Open -&gt; In Progress</li>
 *   <li>In Progress -&gt; Resolved</li>
 *   <li>Resolved -&gt; Closed</li>
 *   <li>Open -&gt; Cancelled</li>
 *   <li>In Progress -&gt; Cancelled</li>
 * </ul>
 * Every other transition is invalid.
 */
@Component(service = TicketStateMachine.class)
public final class TicketStateMachine {

    private static final Map<TicketStatus, Set<TicketStatus>> VALID_TRANSITIONS = buildValidTransitions();

    private static Map<TicketStatus, Set<TicketStatus>> buildValidTransitions() {
        Map<TicketStatus, Set<TicketStatus>> transitions = new EnumMap<>(TicketStatus.class);
        transitions.put(TicketStatus.OPEN, EnumSet.of(TicketStatus.IN_PROGRESS, TicketStatus.CANCELLED));
        transitions.put(TicketStatus.IN_PROGRESS, EnumSet.of(TicketStatus.RESOLVED, TicketStatus.CANCELLED));
        transitions.put(TicketStatus.RESOLVED, EnumSet.of(TicketStatus.CLOSED));
        transitions.put(TicketStatus.CLOSED, EnumSet.noneOf(TicketStatus.class));
        transitions.put(TicketStatus.CANCELLED, EnumSet.noneOf(TicketStatus.class));
        return Collections.unmodifiableMap(transitions);
    }

    /**
     * @return {@code true} if transitioning from {@code currentStatus} to {@code targetStatus} is allowed
     */
    public boolean canTransition(TicketStatus currentStatus, TicketStatus targetStatus) {
        Objects.requireNonNull(currentStatus, "currentStatus");
        Objects.requireNonNull(targetStatus, "targetStatus");
        return VALID_TRANSITIONS.get(currentStatus).contains(targetStatus);
    }

    /**
     * @return the {@code targetStatus} when the transition is valid
     * @throws InvalidStatusTransitionException when the transition is not allowed
     */
    public TicketStatus transition(TicketStatus currentStatus, TicketStatus targetStatus) {
        if (!canTransition(currentStatus, targetStatus)) {
            throw new InvalidStatusTransitionException(currentStatus, targetStatus);
        }
        return targetStatus;
    }
}
