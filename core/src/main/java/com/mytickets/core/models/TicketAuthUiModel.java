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
package com.mytickets.core.models;

import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.models.annotations.DefaultInjectionStrategy;
import org.apache.sling.models.annotations.Model;
import org.apache.sling.models.annotations.injectorspecific.SlingObject;

import com.mytickets.core.security.TicketSecurityConstants;

/**
 * Authentication UI state for ticket application pages (login/logout links).
 */
@Model(adaptables = {Resource.class, SlingHttpServletRequest.class}, defaultInjectionStrategy = DefaultInjectionStrategy.OPTIONAL)
public class TicketAuthUiModel {

    @SlingObject
    private ResourceResolver resourceResolver;

    @SlingObject
    private SlingHttpServletRequest request;

    public String getCurrentUserId() {
        if (request != null && StringUtils.isNotBlank(request.getRemoteUser())) {
            return request.getRemoteUser();
        }
        return resourceResolver == null ? "" : StringUtils.defaultString(resourceResolver.getUserID());
    }

    public boolean isAuthenticated() {
        return TicketAuthUiSupport.isAuthenticated(getCurrentUserId());
    }

    public String getLoginPath() {
        return TicketSecurityConstants.GRANITE_LOGIN_PATH;
    }

    public String getLogoutPath() {
        return TicketAuthUiSupport.buildLogoutPath(request);
    }
}
