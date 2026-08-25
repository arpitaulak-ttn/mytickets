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
package com.mytickets.core.api.resource;

import java.util.Collections;
import java.util.Iterator;

import javax.servlet.http.HttpServletRequest;

import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceProvider;
import org.apache.sling.api.resource.ResourceResolver;
import org.osgi.service.component.annotations.Component;

import com.mytickets.core.api.TicketApiConstants;

/**
 * Provides virtual resources for ticket API paths so sub-path requests resolve in Sling.
 */
@Component(
        service = ResourceProvider.class,
        property = {
            "provider.roots=" + TicketApiConstants.BASE_PATH
        })
public class TicketApiResourceProvider implements ResourceProvider {

    @Override
    public Resource getResource(ResourceResolver resourceResolver, HttpServletRequest request, String path) {
        return createResource(resourceResolver, path);
    }

    @Override
    public Resource getResource(ResourceResolver resourceResolver, String path) {
        return createResource(resourceResolver, path);
    }

    @Override
    public Iterator<Resource> listChildren(Resource parent) {
        return Collections.emptyIterator();
    }

    private Resource createResource(ResourceResolver resourceResolver, String path) {
        if (path == null || !path.startsWith(TicketApiConstants.BASE_PATH)) {
            return null;
        }
        return new TicketApiResource(resourceResolver, path, TicketApiConstants.RESOURCE_TYPE);
    }
}
