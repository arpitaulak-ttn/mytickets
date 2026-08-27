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
package com.mytickets.core.api.filter;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;

import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.servlets.HttpConstants;
import org.apache.sling.engine.EngineConstants;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.propertytypes.ServiceDescription;
import org.osgi.service.component.propertytypes.ServiceRanking;

import com.mytickets.core.api.TicketApiConstants;
import com.mytickets.core.api.support.TicketApiExceptionHandler;
import com.mytickets.core.domain.ForbiddenException;
import com.mytickets.core.domain.UnauthorizedException;
import com.mytickets.core.security.TicketAuthorizationService;

/**
 * Enforces ticket API authentication and group authorization before servlet execution.
 */
@Component(
        service = Filter.class,
        property = {
            EngineConstants.SLING_FILTER_SCOPE + "=" + EngineConstants.FILTER_SCOPE_REQUEST,
            EngineConstants.SLING_FILTER_PATTERN + "=" + TicketApiConstants.BASE_PATH + "(/.*)?"
        })
@ServiceDescription("Authorizes ticket API requests")
@ServiceRanking(9_000)
public class TicketApiAuthorizationFilter implements Filter {

    @Reference
    private transient TicketAuthorizationService authorizationService;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof SlingHttpServletRequest) || !(response instanceof SlingHttpServletResponse)) {
            chain.doFilter(request, response);
            return;
        }

        SlingHttpServletRequest slingRequest = (SlingHttpServletRequest) request;
        SlingHttpServletResponse slingResponse = (SlingHttpServletResponse) response;

        try {
            if (isMutationMethod(slingRequest.getMethod())) {
                authorizationService.requireAgent(slingRequest.getResourceResolver());
            } else {
                authorizationService.requireTicketUser(slingRequest.getResourceResolver());
            }
            chain.doFilter(request, response);
        } catch (UnauthorizedException exception) {
            TicketApiExceptionHandler.handle(slingResponse, exception);
        } catch (ForbiddenException exception) {
            TicketApiExceptionHandler.handle(slingResponse, exception);
        }
    }

    private static boolean isMutationMethod(String method) {
        return HttpConstants.METHOD_POST.equals(method) || "PATCH".equals(method);
    }

    @Override
    public void init(FilterConfig filterConfig) {
        // no-op
    }

    @Override
    public void destroy() {
        // no-op
    }
}
