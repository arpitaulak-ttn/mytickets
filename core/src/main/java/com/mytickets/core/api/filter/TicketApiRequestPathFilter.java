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

import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.request.RequestPathInfo;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.wrappers.SlingHttpServletRequestWrapper;
import org.apache.sling.engine.EngineConstants;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.propertytypes.ServiceDescription;
import org.osgi.service.component.propertytypes.ServiceRanking;

import com.mytickets.core.api.TicketApiConstants;
import com.mytickets.core.api.support.TicketApiRequestPathSupport;

/**
 * Ensures {@link RequestPathInfo#getResourcePath()} is populated for virtual ticket API resources.
 *
 * <p>Without this, Granite's {@code InnerCacheFilter} can throw a {@link NullPointerException}
 * before the servlet runs.
 */
@Component(
        service = Filter.class,
        property = {
            EngineConstants.SLING_FILTER_SCOPE + "=" + EngineConstants.FILTER_SCOPE_REQUEST,
            EngineConstants.SLING_FILTER_PATTERN + "=" + TicketApiConstants.BASE_PATH + "(/.*)?"
        })
@ServiceDescription("Populates ticket API request path info for virtual resources")
@ServiceRanking(10_000)
public class TicketApiRequestPathFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof SlingHttpServletRequest)) {
            chain.doFilter(request, response);
            return;
        }

        SlingHttpServletRequest slingRequest = (SlingHttpServletRequest) request;
        String resolvedPath = TicketApiRequestPathSupport.resolveResourcePath(slingRequest);
        RequestPathInfo pathInfo = slingRequest.getRequestPathInfo();
        if (StringUtils.isNotBlank(resolvedPath)
                && (pathInfo == null || StringUtils.isBlank(pathInfo.getResourcePath()))) {
            slingRequest = new ResourcePathFixingRequestWrapper(slingRequest, resolvedPath);
        }

        chain.doFilter(slingRequest, response);
    }

    @Override
    public void init(FilterConfig filterConfig) {
        // no-op
    }

    @Override
    public void destroy() {
        // no-op
    }

    private static final class ResourcePathFixingRequestWrapper extends SlingHttpServletRequestWrapper {

        private final String resourcePath;
        private RequestPathInfo requestPathInfo;

        private ResourcePathFixingRequestWrapper(SlingHttpServletRequest request, String resourcePath) {
            super(request);
            this.resourcePath = resourcePath;
        }

        @Override
        public RequestPathInfo getRequestPathInfo() {
            if (requestPathInfo == null) {
                RequestPathInfo original = super.getRequestPathInfo();
                requestPathInfo = new ResourcePathFixingRequestPathInfo(original, resourcePath);
            }
            return requestPathInfo;
        }
    }

    private static final class ResourcePathFixingRequestPathInfo implements RequestPathInfo {

        private final RequestPathInfo delegate;
        private final String resourcePath;

        private ResourcePathFixingRequestPathInfo(RequestPathInfo delegate, String resourcePath) {
            this.delegate = delegate;
            this.resourcePath = resourcePath;
        }

        @Override
        public String getResourcePath() {
            return resourcePath;
        }

        @Override
        public String getExtension() {
            return delegate == null ? null : delegate.getExtension();
        }

        @Override
        public String getSelectorString() {
            return delegate == null ? null : delegate.getSelectorString();
        }

        @Override
        public String[] getSelectors() {
            return delegate == null ? new String[0] : delegate.getSelectors();
        }

        @Override
        public String getSuffix() {
            return delegate == null ? null : delegate.getSuffix();
        }

        @Override
        public Resource getSuffixResource() {
            return delegate == null ? null : delegate.getSuffixResource();
        }
    }
}
