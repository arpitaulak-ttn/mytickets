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
package com.mytickets.core.testcontext;

import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import javax.jcr.RepositoryException;

import org.apache.jackrabbit.api.security.user.Authorizable;
import org.apache.jackrabbit.api.security.user.UserManager;
import org.apache.sling.api.resource.ResourceResolver;

import io.wcm.testing.mock.aem.junit5.AemContext;

/**
 * Test helpers for repository and persistence tests.
 */
public final class RepositoryTestSupport {

    private RepositoryTestSupport() {
        // utility
    }

    public static void registerKnownUsers(AemContext context, String... userIds) throws RepositoryException {
        UserManager userManager = mock(UserManager.class);
        for (String userId : userIds) {
            lenient().when(userManager.getAuthorizable(userId)).thenReturn(mock(Authorizable.class));
        }
        lenient().when(userManager.getAuthorizable("unknown-user")).thenReturn(null);
        lenient().when(userManager.getAuthorizable("unknown-agent")).thenReturn(null);
        context.registerAdapter(ResourceResolver.class, UserManager.class, userManager);
    }
}
