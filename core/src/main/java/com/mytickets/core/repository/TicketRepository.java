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

import java.util.List;
import java.util.Optional;

import org.apache.sling.api.resource.PersistenceException;
import org.apache.sling.api.resource.ResourceResolver;

import com.mytickets.core.domain.Ticket;
import com.mytickets.core.domain.TicketStatus;

/**
 * JCR persistence operations for tickets.
 */
public interface TicketRepository {

    Ticket create(ResourceResolver resolver, Ticket ticket) throws PersistenceException;

    Ticket update(ResourceResolver resolver, Ticket ticket) throws PersistenceException;

    Optional<Ticket> findById(ResourceResolver resolver, String ticketId);

    boolean exists(ResourceResolver resolver, String ticketId);

    List<Ticket> findAll(ResourceResolver resolver, TicketStatus status, String keyword);
}
