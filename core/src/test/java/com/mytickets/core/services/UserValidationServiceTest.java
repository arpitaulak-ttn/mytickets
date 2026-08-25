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
package com.mytickets.core.services;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import javax.jcr.RepositoryException;

import org.apache.jackrabbit.api.security.user.Authorizable;
import org.apache.jackrabbit.api.security.user.UserManager;
import org.apache.sling.api.resource.ResourceResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mytickets.core.domain.UserNotFoundException;
import com.mytickets.core.domain.ValidationException;
import com.mytickets.core.testcontext.AppAemContext;

import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;

@ExtendWith({AemContextExtension.class, MockitoExtension.class})
class UserValidationServiceTest {

    private final AemContext context = AppAemContext.newAemContext();

    @Mock
    private UserManager userManager;

    private UserValidationService userValidationService;

    @BeforeEach
    void setUp() throws RepositoryException {
        userValidationService = new UserValidationService();
        context.registerAdapter(ResourceResolver.class, UserManager.class, userManager);
        lenient().when(userManager.getAuthorizable("admin")).thenReturn(mock(Authorizable.class));
        lenient().when(userManager.getAuthorizable("agent1")).thenReturn(mock(Authorizable.class));
        lenient().when(userManager.getAuthorizable("unknown-user")).thenReturn(null);
    }

    @Test
    void requireExistingUserPassesForKnownUser() {
        assertDoesNotThrow(() -> userValidationService.requireExistingUser(
                context.resourceResolver(), "createdBy", "admin"));
    }

    @Test
    void requireExistingUserFailsForUnknownUser() {
        assertThrows(UserNotFoundException.class,
                () -> userValidationService.requireExistingUser(
                        context.resourceResolver(), "assignedTo", "unknown-user"));
    }

    @Test
    void requireExistingUserFailsForBlankUserId() {
        assertThrows(ValidationException.class,
                () -> userValidationService.requireExistingUser(
                        context.resourceResolver(), "createdBy", " "));
    }

    @Test
    void requireExistingUserIfPresentSkipsNull() {
        assertDoesNotThrow(() -> userValidationService.requireExistingUserIfPresent(
                context.resourceResolver(), "assignedTo", null));
    }
}
