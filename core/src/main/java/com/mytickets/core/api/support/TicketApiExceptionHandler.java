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
package com.mytickets.core.api.support;

import java.io.IOException;

import org.apache.sling.api.SlingHttpServletResponse;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mytickets.core.api.TicketApiConstants;
import com.mytickets.core.api.dto.ErrorResponse;
import com.mytickets.core.domain.ForbiddenException;
import com.mytickets.core.domain.InvalidStatusTransitionException;
import com.mytickets.core.domain.TicketNotFoundException;
import com.mytickets.core.domain.UnauthorizedException;
import com.mytickets.core.domain.UserNotFoundException;
import com.mytickets.core.domain.ValidationException;

/**
 * Maps exceptions to HTTP status codes and error JSON responses.
 */
public final class TicketApiExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(TicketApiExceptionHandler.class);

    private TicketApiExceptionHandler() {
        // utility
    }

    public static void handle(SlingHttpServletResponse response, Exception exception) throws IOException {
        if (exception instanceof UnauthorizedException) {
            writeError(response, SlingHttpServletResponse.SC_UNAUTHORIZED,
                    UnauthorizedException.ERROR_CODE, exception.getMessage());
            return;
        }
        if (exception instanceof ForbiddenException) {
            writeError(response, SlingHttpServletResponse.SC_FORBIDDEN,
                    ForbiddenException.ERROR_CODE, exception.getMessage());
            return;
        }
        if (exception instanceof UserNotFoundException) {
            writeError(response, SlingHttpServletResponse.SC_NOT_FOUND,
                    UserNotFoundException.ERROR_CODE, exception.getMessage());
            return;
        }
        if (exception instanceof TicketNotFoundException) {
            writeError(response, SlingHttpServletResponse.SC_NOT_FOUND,
                    TicketNotFoundException.ERROR_CODE, exception.getMessage());
            return;
        }
        if (exception instanceof InvalidStatusTransitionException) {
            InvalidStatusTransitionException transition = (InvalidStatusTransitionException) exception;
            writeError(response, SlingHttpServletResponse.SC_CONFLICT,
                    transition.getErrorCode(), transition.getMessage());
            return;
        }
        if (exception instanceof ValidationException) {
            writeError(response, SlingHttpServletResponse.SC_BAD_REQUEST,
                    ValidationException.ERROR_CODE, exception.getMessage());
            return;
        }
        if (exception instanceof InvalidRequestException) {
            InvalidRequestException invalidRequest = (InvalidRequestException) exception;
            writeError(response, SlingHttpServletResponse.SC_BAD_REQUEST,
                    invalidRequest.getErrorCode(), invalidRequest.getMessage());
            return;
        }
        if (exception instanceof JsonProcessingException) {
            writeError(response, SlingHttpServletResponse.SC_BAD_REQUEST,
                    TicketApiConstants.ERROR_CODE_INVALID_REQUEST, "Invalid JSON request body");
            return;
        }
        if (exception instanceof NotFoundRouteException) {
            writeError(response, SlingHttpServletResponse.SC_NOT_FOUND,
                    TicketNotFoundException.ERROR_CODE, exception.getMessage());
            return;
        }

        LOG.error("Unexpected ticket API error", exception);
        writeError(response, SlingHttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                TicketApiConstants.ERROR_CODE_INTERNAL_ERROR, "An unexpected error occurred");
    }

    public static void writeError(SlingHttpServletResponse response, int status, String code, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType(TicketApiConstants.CONTENT_TYPE_JSON);
        TicketApiJsonSupport.writeValue(response.getWriter(), new ErrorResponse(code, message));
    }
}
