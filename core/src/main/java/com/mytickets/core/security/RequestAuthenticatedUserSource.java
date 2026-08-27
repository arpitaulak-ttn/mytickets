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
package com.mytickets.core.security;

import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.osgi.service.component.annotations.Component;

/**
 * Request-scoped authenticated user source bound by {@link AuthenticatedUserRequestFilter}.
 */
@Component(service = { AuthenticatedUserSource.class, RequestAuthenticatedUserSource.class })
public class RequestAuthenticatedUserSource implements AuthenticatedUserSource {

    private static final ThreadLocal<String> CURRENT_USER = new ThreadLocal<>();

    public void bind(String userId) {
        if (StringUtils.isNotBlank(userId)) {
            CURRENT_USER.set(userId);
        } else {
            CURRENT_USER.remove();
        }
    }

    public void clear() {
        CURRENT_USER.remove();
    }

    @Override
    public Optional<String> getAuthenticatedUserId() {
        return Optional.ofNullable(CURRENT_USER.get()).filter(StringUtils::isNotBlank);
    }
}
