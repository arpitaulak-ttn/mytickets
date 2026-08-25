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

import static com.mytickets.core.repository.RepositoryConstants.COMMENTS_NODE_NAME;
import static com.mytickets.core.repository.RepositoryConstants.TICKETS_ROOT;
import static com.mytickets.core.repository.RepositoryConstants.TICKET_RESOURCE_TYPE;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.sling.api.resource.PersistenceException;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceResolver;
import org.osgi.service.component.annotations.Component;

import com.mytickets.core.domain.Comment;
import com.mytickets.core.domain.TicketNotFoundException;

/**
 * JCR implementation of {@link CommentRepository}.
 */
@Component(service = CommentRepository.class)
public class JcrCommentRepository implements CommentRepository {

    @Override
    public Comment create(ResourceResolver resolver, Comment comment) throws PersistenceException {
        Resource ticketResource = requireTicketResource(resolver, comment.getTicketId());
        Resource commentsContainer = ticketResource.getChild(COMMENTS_NODE_NAME);
        if (commentsContainer == null) {
            Map<String, Object> folderProperties = new HashMap<>();
            folderProperties.put("jcr:primaryType", "nt:unstructured");
            commentsContainer = resolver.create(ticketResource, COMMENTS_NODE_NAME, folderProperties);
        }
        resolver.create(commentsContainer, comment.getId(), CommentMapper.toProperties(comment));
        return comment;
    }

    @Override
    public List<Comment> findByTicketId(ResourceResolver resolver, String ticketId) {
        Resource ticketResource = resolver.getResource(ticketPath(ticketId));
        if (ticketResource == null || !TICKET_RESOURCE_TYPE.equals(ticketResource.getResourceType())) {
            return List.of();
        }
        Resource commentsContainer = ticketResource.getChild(COMMENTS_NODE_NAME);
        if (commentsContainer == null) {
            return List.of();
        }
        List<Comment> comments = new ArrayList<>();
        for (Resource child : commentsContainer.getChildren()) {
            comments.add(CommentMapper.fromResource(child));
        }
        return comments;
    }

    private static Resource requireTicketResource(ResourceResolver resolver, String ticketId) throws PersistenceException {
        Resource resource = resolver.getResource(ticketPath(ticketId));
        if (resource == null || !TICKET_RESOURCE_TYPE.equals(resource.getResourceType())) {
            throw new TicketNotFoundException(ticketId);
        }
        return resource;
    }

    private static String ticketPath(String ticketId) {
        return TICKETS_ROOT + "/" + ticketId;
    }
}
