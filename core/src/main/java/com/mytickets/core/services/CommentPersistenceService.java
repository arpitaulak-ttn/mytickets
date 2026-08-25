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
package com.mytickets.core.services;

import java.time.Instant;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.resource.LoginException;
import org.apache.sling.api.resource.PersistenceException;
import org.apache.sling.api.resource.ResourceResolver;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import com.mytickets.core.domain.Comment;
import com.mytickets.core.domain.TicketNotFoundException;
import com.mytickets.core.domain.ValidationException;
import com.mytickets.core.repository.CommentRepository;
import com.mytickets.core.repository.IdGenerator;
import com.mytickets.core.repository.TicketRepository;

/**
 * Coordinates comment validation and JCR persistence.
 */
@Component(service = CommentPersistenceService.class)
public class CommentPersistenceService {

    @Reference
    private ServiceResourceResolverSupplier resourceResolverProvider;

    @Reference
    private CommentRepository commentRepository;

    @Reference
    private TicketRepository ticketRepository;

    @Reference
    private UserValidationService userValidationService;

    public Comment createComment(String ticketId, String message, String createdBy) {
        if (StringUtils.isBlank(message)) {
            throw new ValidationException("message", "Message is required");
        }
        try (ResourceResolver resolver = resourceResolverProvider.getServiceResourceResolver()) {
            if (!ticketRepository.exists(resolver, ticketId)) {
                throw new TicketNotFoundException(ticketId);
            }
            userValidationService.requireExistingUser(resolver, "createdBy", createdBy);

            Comment comment = new Comment(
                    IdGenerator.newCommentId(),
                    ticketId,
                    message.trim(),
                    createdBy,
                    Instant.now().toString());
            commentRepository.create(resolver, comment);
            resolver.commit();
            return comment;
        } catch (LoginException | PersistenceException e) {
            throw new IllegalStateException("Failed to create comment", e);
        }
    }

    public List<Comment> listComments(String ticketId) {
        try (ResourceResolver resolver = resourceResolverProvider.getServiceResourceResolver()) {
            if (!ticketRepository.exists(resolver, ticketId)) {
                throw new TicketNotFoundException(ticketId);
            }
            return commentRepository.findByTicketId(resolver, ticketId);
        } catch (LoginException e) {
            throw new IllegalStateException("Failed to list comments", e);
        }
    }
}
