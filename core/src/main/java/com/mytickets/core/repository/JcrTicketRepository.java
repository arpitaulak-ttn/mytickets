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

import static com.mytickets.core.repository.RepositoryConstants.PN_ASSIGNED_TO;
import static com.mytickets.core.repository.RepositoryConstants.PN_DESCRIPTION;
import static com.mytickets.core.repository.RepositoryConstants.PN_PRIORITY;
import static com.mytickets.core.repository.RepositoryConstants.PN_STATUS;
import static com.mytickets.core.repository.RepositoryConstants.PN_TITLE;
import static com.mytickets.core.repository.RepositoryConstants.PN_UPDATED_AT;
import static com.mytickets.core.repository.RepositoryConstants.TICKETS_ROOT;
import static com.mytickets.core.repository.RepositoryConstants.TICKET_RESOURCE_TYPE;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.jcr.RepositoryException;
import javax.jcr.Session;
import javax.jcr.query.Query;
import javax.jcr.query.QueryManager;
import javax.jcr.query.QueryResult;
import javax.jcr.query.Row;
import javax.jcr.query.RowIterator;

import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.resource.ModifiableValueMap;
import org.apache.sling.api.resource.PersistenceException;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceResolver;
import org.osgi.service.component.annotations.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mytickets.core.domain.Ticket;
import com.mytickets.core.domain.TicketNotFoundException;
import com.mytickets.core.domain.TicketStatus;

/**
 * JCR implementation of {@link TicketRepository}.
 */
@Component(service = TicketRepository.class)
public class JcrTicketRepository implements TicketRepository {

    private static final Logger LOG = LoggerFactory.getLogger(JcrTicketRepository.class);

    @Override
    public Ticket create(ResourceResolver resolver, Ticket ticket) throws PersistenceException {
        Resource root = requireTicketsRoot(resolver);
        resolver.create(root, ticket.getId(), TicketMapper.toProperties(ticket));
        return ticket;
    }

    @Override
    public Ticket update(ResourceResolver resolver, Ticket ticket) throws PersistenceException {
        Resource resource = requireTicketResource(resolver, ticket.getId());
        ModifiableValueMap properties = resource.adaptTo(ModifiableValueMap.class);
        if (properties == null) {
            throw new PersistenceException("Unable to update ticket: " + ticket.getId());
        }
        properties.put(PN_TITLE, ticket.getTitle());
        properties.put(PN_DESCRIPTION, ticket.getDescription());
        properties.put(PN_PRIORITY, ticket.getPriority().getValue());
        properties.put(PN_STATUS, ticket.getStatus().getValue());
        properties.put(PN_UPDATED_AT, ticket.getUpdatedAt());
        if (ticket.getAssignedTo() != null) {
            properties.put(PN_ASSIGNED_TO, ticket.getAssignedTo());
        } else {
            properties.remove(PN_ASSIGNED_TO);
        }
        return ticket;
    }

    @Override
    public Optional<Ticket> findById(ResourceResolver resolver, String ticketId) {
        Resource resource = resolver.getResource(ticketPath(ticketId));
        if (resource == null || !TICKET_RESOURCE_TYPE.equals(resource.getResourceType())) {
            return Optional.empty();
        }
        return Optional.of(TicketMapper.fromResource(resource));
    }

    @Override
    public boolean exists(ResourceResolver resolver, String ticketId) {
        return findById(resolver, ticketId).isPresent();
    }

    @Override
    public List<Ticket> findAll(ResourceResolver resolver, TicketStatus status, String keyword) {
        List<Ticket> tickets = queryTickets(resolver, status);
        if (StringUtils.isBlank(keyword)) {
            return tickets;
        }
        String normalizedKeyword = keyword.toLowerCase(Locale.ROOT);
        return tickets.stream()
                .filter(ticket -> matchesKeyword(ticket, normalizedKeyword))
                .collect(Collectors.toList());
    }

    private List<Ticket> queryTickets(ResourceResolver resolver, TicketStatus status) {
        Session session = resolver.adaptTo(Session.class);
        if (session == null) {
            return findTicketsByTraversal(resolver, status);
        }
        try {
            QueryManager queryManager = session.getWorkspace().getQueryManager();
            StringBuilder sql = new StringBuilder()
                    .append("SELECT ticket.* FROM [nt:unstructured] AS ticket ")
                    .append("WHERE ISDESCENDANTNODE(ticket, '")
                    .append(TICKETS_ROOT)
                    .append("') AND ticket.[sling:resourceType] = '")
                    .append(TICKET_RESOURCE_TYPE)
                    .append("'");
            if (status != null) {
                sql.append(" AND ticket.[")
                        .append(PN_STATUS)
                        .append("] = '")
                        .append(escapeSqlLiteral(status.getValue()))
                        .append("'");
            }
            Query query = queryManager.createQuery(sql.toString(), Query.JCR_SQL2);
            QueryResult result = query.execute();
            RowIterator rows = result.getRows();
            List<Ticket> tickets = new ArrayList<>();
            while (rows.hasNext()) {
                Row row = rows.nextRow();
                String path = row.getPath();
                Resource resource = resolver.getResource(path);
                if (resource != null) {
                    tickets.add(TicketMapper.fromResource(resource));
                }
            }
            return tickets;
        } catch (RepositoryException e) {
            LOG.warn("JCR-SQL2 query failed, falling back to child traversal", e);
            return findTicketsByTraversal(resolver, status);
        }
    }

    private List<Ticket> findTicketsByTraversal(ResourceResolver resolver, TicketStatus status) {
        Resource root = resolver.getResource(TICKETS_ROOT);
        if (root == null) {
            return List.of();
        }
        List<Ticket> tickets = new ArrayList<>();
        for (Resource child : root.getChildren()) {
            if (!TICKET_RESOURCE_TYPE.equals(child.getResourceType())) {
                continue;
            }
            Ticket ticket = TicketMapper.fromResource(child);
            if (status == null || status == ticket.getStatus()) {
                tickets.add(ticket);
            }
        }
        return tickets;
    }

    private static boolean matchesKeyword(Ticket ticket, String normalizedKeyword) {
        return StringUtils.contains(ticket.getTitle().toLowerCase(Locale.ROOT), normalizedKeyword)
                || StringUtils.contains(ticket.getDescription().toLowerCase(Locale.ROOT), normalizedKeyword);
    }

    private static Resource requireTicketsRoot(ResourceResolver resolver) throws PersistenceException {
        Resource root = resolver.getResource(TICKETS_ROOT);
        if (root == null) {
            throw new PersistenceException("Tickets root not found: " + TICKETS_ROOT);
        }
        return root;
    }

    private static Resource requireTicketResource(ResourceResolver resolver, String ticketId) {
        Resource resource = resolver.getResource(ticketPath(ticketId));
        if (resource == null || !TICKET_RESOURCE_TYPE.equals(resource.getResourceType())) {
            throw new TicketNotFoundException(ticketId);
        }
        return resource;
    }

    private static String ticketPath(String ticketId) {
        return TICKETS_ROOT + "/" + ticketId;
    }

    private static String escapeSqlLiteral(String value) {
        return value.replace("'", "''");
    }
}
