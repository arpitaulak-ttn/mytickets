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

import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.resource.ResourceResolver;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import com.mytickets.core.domain.Comment;
import com.mytickets.core.domain.ValidationException;
import com.mytickets.core.security.TicketAuthorizationService;
import com.mytickets.core.services.dto.CommentListResult;
import com.mytickets.core.services.dto.CreateCommentRequest;

/**
 * Application service for comment operations. Sits above persistence and below the HTTP/API layer.
 */
@Component(service = CommentService.class)
public class CommentService {

    @Reference
    private CommentPersistenceService commentPersistenceService;

    @Reference
    private TicketAuthorizationService authorizationService;

    public Comment createComment(ResourceResolver resourceResolver, String ticketId, CreateCommentRequest request) {
        validateCreateRequest(request);
        String callerUserId = authorizationService.getAuthenticatedUserId(resourceResolver);
        return commentPersistenceService.createComment(ticketId, request.getMessage(), callerUserId);
    }

    public CommentListResult listComments(String ticketId) {
        return new CommentListResult(commentPersistenceService.listComments(ticketId));
    }

    private static void validateCreateRequest(CreateCommentRequest request) {
        if (request == null) {
            throw new ValidationException("request", "Request is required");
        }
        if (StringUtils.isBlank(request.getMessage())) {
            throw new ValidationException("message", "message is required");
        }
    }
}
