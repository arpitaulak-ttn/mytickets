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
import org.apache.sling.models.annotations.Default;
import org.apache.sling.models.annotations.DefaultInjectionStrategy;
import org.apache.sling.models.annotations.Model;
import org.apache.sling.models.annotations.injectorspecific.OSGiService;
import org.apache.sling.models.annotations.injectorspecific.SlingObject;
import org.apache.sling.models.annotations.injectorspecific.ValueMapValue;
import org.apache.sling.settings.SlingSettingsService;

import com.mytickets.core.security.TicketAuthorizationService;
import com.mytickets.core.security.TicketSecurityConstants;

/**
 * Author configuration for the ticket list component. Does not load ticket data.
 */
@Model(adaptables = {Resource.class, SlingHttpServletRequest.class}, defaultInjectionStrategy = DefaultInjectionStrategy.OPTIONAL)
public class TicketListModel {

    @ValueMapValue
    private String apiBasePath;

    @ValueMapValue
    private String detailPagePath;

    @ValueMapValue
    private String createPagePath;

    @ValueMapValue
    @Default(values = "Tickets")
    private String resultsHeading;

    @ValueMapValue
    @Default(values = "No tickets found.")
    private String emptyMessage;

    @SlingObject
    private ResourceResolver resourceResolver;

    @SlingObject
    private SlingHttpServletRequest request;

    @OSGiService
    private SlingSettingsService slingSettings;

    @OSGiService
    private TicketAuthorizationService authorizationService;

    public String getApiBasePath() {
        return StringUtils.defaultIfBlank(apiBasePath, TicketUiConstants.DEFAULT_API_BASE_PATH);
    }

    public String getDetailPagePath() {
        return TicketUiPathSupport.mapPagePath(resourceResolver, request, slingSettings, detailPagePath);
    }

    public String getCreatePagePath() {
        return TicketUiPathSupport.mapPagePath(resourceResolver, request, slingSettings, createPagePath);
    }

    public String getResultsHeading() {
        return resultsHeading;
    }

    public String getEmptyMessage() {
        return emptyMessage;
    }

    public boolean isCanWrite() {
        return authorizationService != null && authorizationService.canWrite(resourceResolver, getCurrentUserId());
    }

    public String getCurrentUserId() {
        if (request != null && StringUtils.isNotBlank(request.getRemoteUser())) {
            return request.getRemoteUser();
        }
        return resourceResolver == null ? "" : StringUtils.defaultString(resourceResolver.getUserID());
    }

    public String getLoginPath() {
        return TicketSecurityConstants.GRANITE_LOGIN_PATH;
    }
}
