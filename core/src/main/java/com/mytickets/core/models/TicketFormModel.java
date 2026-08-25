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

import java.util.Collections;
import java.util.List;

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

/**
 * Author configuration for the ticket form component. Does not load or persist ticket data.
 */
@Model(adaptables = Resource.class, defaultInjectionStrategy = DefaultInjectionStrategy.OPTIONAL)
public class TicketFormModel {

    private static final List<AssigneeOption> DEFAULT_ASSIGNEES = List.of(
            new AssigneeOption("agent1", "Agent 1"),
            new AssigneeOption("agent2", "Agent 2"),
            new AssigneeOption("agent3", "Agent 3"));

    @ValueMapValue
    private String apiBasePath;

    @ValueMapValue
    private String listPagePath;

    @ValueMapValue
    private String detailPagePath;

    @ValueMapValue
    @Default(values = "admin")
    private String defaultCreatedBy;

    @ValueMapValue
    @Default(values = TicketUiConstants.REDIRECT_DETAIL)
    private String successRedirectTarget;

    @SlingObject
    private ResourceResolver resourceResolver;

    @SlingObject
    private SlingHttpServletRequest request;

    @OSGiService
    private SlingSettingsService slingSettings;

    public String getApiBasePath() {
        return StringUtils.defaultIfBlank(apiBasePath, TicketUiConstants.DEFAULT_API_BASE_PATH);
    }

    public String getListPagePath() {
        return TicketUiPathSupport.mapPagePath(resourceResolver, request, slingSettings, listPagePath);
    }

    public String getDetailPagePath() {
        return TicketUiPathSupport.mapPagePath(resourceResolver, request, slingSettings, detailPagePath);
    }

    public String getDefaultCreatedBy() {
        return defaultCreatedBy;
    }

    public String getSuccessRedirectTarget() {
        return StringUtils.defaultIfBlank(successRedirectTarget, TicketUiConstants.REDIRECT_DETAIL);
    }

    public boolean isRedirectToDetail() {
        return TicketUiConstants.REDIRECT_DETAIL.equalsIgnoreCase(getSuccessRedirectTarget());
    }

    public List<AssigneeOption> getAssigneeOptions() {
        return Collections.unmodifiableList(DEFAULT_ASSIGNEES);
    }
}
