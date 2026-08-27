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
package com.mytickets.core.api.servlet;

import java.io.IOException;

import javax.servlet.Servlet;
import javax.servlet.ServletException;

import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.servlets.HttpConstants;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.apache.sling.servlets.annotations.SlingServletPaths;
import org.apache.sling.servlets.annotations.SlingServletResourceTypes;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.propertytypes.ServiceDescription;

import com.fasterxml.jackson.databind.JsonNode;
import com.mytickets.core.api.TicketApiConstants;
import com.mytickets.core.api.TicketApiPath;
import com.mytickets.core.api.TicketApiPathParser;
import com.mytickets.core.api.dto.CommentListResponse;
import com.mytickets.core.api.dto.CommentResponse;
import com.mytickets.core.api.dto.TicketListResponse;
import com.mytickets.core.api.dto.TicketResponse;
import com.mytickets.core.api.support.InvalidRequestException;
import com.mytickets.core.api.support.NotFoundRouteException;
import com.mytickets.core.api.support.RequestBodyParser;
import com.mytickets.core.api.support.TicketApiRequestPathSupport;
import com.mytickets.core.api.support.TicketApiExceptionHandler;
import com.mytickets.core.api.support.TicketApiJsonSupport;
import com.mytickets.core.api.support.TicketResponseMapper;
import com.mytickets.core.domain.Comment;
import com.mytickets.core.domain.Ticket;
import com.mytickets.core.services.CommentService;
import com.mytickets.core.services.TicketService;
import com.mytickets.core.services.dto.CreateCommentRequest;
import com.mytickets.core.services.dto.CreateTicketRequest;
import com.mytickets.core.services.dto.UpdateTicketRequest;

/**
 * Path-bound REST servlet for ticket management. Delegates all business logic to application services.
 */
@Component(service = { Servlet.class })
@SlingServletPaths(TicketApiConstants.BASE_PATH)
@SlingServletResourceTypes(
        resourceTypes = TicketApiConstants.RESOURCE_TYPE,
        methods = {
            HttpConstants.METHOD_GET,
            HttpConstants.METHOD_POST,
            "PATCH"
        })
@ServiceDescription("Ticket REST API")
public class TicketsApiServlet extends SlingAllMethodsServlet {

    private static final long serialVersionUID = 1L;

    private static final String METHOD_PATCH = "PATCH";

    @Reference
    private transient TicketService ticketService;

    @Reference
    private transient CommentService commentService;

    @Override
    protected void service(SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType(TicketApiConstants.CONTENT_TYPE_JSON);
        try {
            TicketApiPath path = TicketApiPathParser.parse(TicketApiRequestPathSupport.resolveResourcePath(request));
            if (path.getType() == TicketApiPath.Type.NOT_FOUND) {
                throw new NotFoundRouteException();
            }

            String method = request.getMethod();
            switch (path.getType()) {
                case COLLECTION:
                    handleCollection(method, request, response);
                    break;
                case TICKET_BY_ID:
                    handleTicketById(method, request, response, path.getTicketId());
                    break;
                case STATUS:
                    handleStatus(method, request, response, path.getTicketId());
                    break;
                case COMMENTS:
                    handleComments(method, request, response, path.getTicketId());
                    break;
                default:
                    throw new NotFoundRouteException();
            }
        } catch (Exception exception) {
            TicketApiExceptionHandler.handle(response, exception);
        }
    }

    private void handleCollection(String method, SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws IOException {
        if (HttpConstants.METHOD_GET.equals(method)) {
            listTickets(request, response);
            return;
        }
        if (HttpConstants.METHOD_POST.equals(method)) {
            createTicket(request, response);
            return;
        }
        throw new InvalidRequestException("Method not allowed for this endpoint");
    }

    private void handleTicketById(String method, SlingHttpServletRequest request, SlingHttpServletResponse response,
            String ticketId) throws IOException {
        if (HttpConstants.METHOD_GET.equals(method)) {
            getTicket(response, ticketId);
            return;
        }
        if (METHOD_PATCH.equals(method)) {
            updateTicket(request, response, ticketId);
            return;
        }
        throw new InvalidRequestException("Method not allowed for this endpoint");
    }

    private void handleStatus(String method, SlingHttpServletRequest request, SlingHttpServletResponse response,
            String ticketId) throws IOException {
        if (!HttpConstants.METHOD_POST.equals(method)) {
            throw new InvalidRequestException("Method not allowed for this endpoint");
        }
        requireJsonBody(request);
        JsonNode body = TicketApiJsonSupport.readTree(request.getInputStream());
        String status = RequestBodyParser.parseStatusChange(body);
        Ticket updated = ticketService.changeTicketStatus(ticketId, status);
        writeJson(response, SlingHttpServletResponse.SC_OK, TicketResponseMapper.toTicketResponse(updated));
    }

    private void handleComments(String method, SlingHttpServletRequest request, SlingHttpServletResponse response,
            String ticketId) throws IOException {
        if (HttpConstants.METHOD_GET.equals(method)) {
            CommentListResponse comments = TicketResponseMapper.toCommentListResponse(
                    commentService.listComments(ticketId));
            writeJson(response, SlingHttpServletResponse.SC_OK, comments);
            return;
        }
        if (HttpConstants.METHOD_POST.equals(method)) {
            requireJsonBody(request);
            JsonNode body = TicketApiJsonSupport.readTree(request.getInputStream());
            CreateCommentRequest createRequest = RequestBodyParser.parseCreateComment(body);
            Comment created = commentService.createComment(request.getResourceResolver(), ticketId, createRequest);
            writeJson(response, SlingHttpServletResponse.SC_CREATED, TicketResponseMapper.toCommentResponse(created));
            return;
        }
        throw new InvalidRequestException("Method not allowed for this endpoint");
    }

    private void listTickets(SlingHttpServletRequest request, SlingHttpServletResponse response) throws IOException {
        String keyword = request.getParameter("q");
        String status = request.getParameter("status");
        TicketListResponse listResponse = TicketResponseMapper.toTicketListResponse(
                ticketService.listTickets(keyword, status));
        writeJson(response, SlingHttpServletResponse.SC_OK, listResponse);
    }

    private void createTicket(SlingHttpServletRequest request, SlingHttpServletResponse response) throws IOException {
        requireJsonBody(request);
        JsonNode body = TicketApiJsonSupport.readTree(request.getInputStream());
        CreateTicketRequest createRequest = RequestBodyParser.parseCreateTicket(body);
        Ticket created = ticketService.createTicket(request.getResourceResolver(), createRequest);
        writeJson(response, SlingHttpServletResponse.SC_CREATED, TicketResponseMapper.toTicketResponse(created));
    }

    private void getTicket(SlingHttpServletResponse response, String ticketId) throws IOException {
        Ticket ticket = ticketService.getTicket(ticketId);
        writeJson(response, SlingHttpServletResponse.SC_OK, TicketResponseMapper.toTicketResponse(ticket));
    }

    private void updateTicket(SlingHttpServletRequest request, SlingHttpServletResponse response, String ticketId)
            throws IOException {
        requireJsonBody(request);
        JsonNode body = TicketApiJsonSupport.readTree(request.getInputStream());
        UpdateTicketRequest updateRequest = RequestBodyParser.parseUpdateTicket(body);
        Ticket updated = ticketService.updateTicket(request.getResourceResolver(), ticketId, updateRequest);
        writeJson(response, SlingHttpServletResponse.SC_OK, TicketResponseMapper.toTicketResponse(updated));
    }

    private static void requireJsonBody(SlingHttpServletRequest request) {
        String contentType = request.getContentType();
        if (StringUtils.isNotBlank(contentType) && !contentType.startsWith(TicketApiConstants.CONTENT_TYPE_JSON)) {
            throw new InvalidRequestException("Content-Type must be application/json");
        }
    }

    private static void writeJson(SlingHttpServletResponse response, int status, Object body) throws IOException {
        response.setStatus(status);
        TicketApiJsonSupport.writeValue(response.getWriter(), body);
    }
}
