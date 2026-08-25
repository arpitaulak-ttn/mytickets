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

import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceMetadata;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ValueMap;

import com.mytickets.core.api.TicketApiConstants;

/**
 * Lightweight virtual resource for ticket API paths.
 */
final class TicketApiResource implements Resource {

    private final ResourceResolver resourceResolver;
    private final String path;
    private final String resourceType;

    TicketApiResource(ResourceResolver resourceResolver, String path, String resourceType) {
        this.resourceResolver = resourceResolver;
        this.path = path;
        this.resourceType = resourceType;
    }

    @Override
    public String getPath() {
        return path;
    }

    @Override
    public String getName() {
        int index = path.lastIndexOf('/');
        return index >= 0 ? path.substring(index + 1) : path;
    }

    @Override
    public Resource getParent() {
        if (TicketApiConstants.BASE_PATH.equals(path)) {
            return null;
        }
        int index = path.lastIndexOf('/');
        if (index <= 0) {
            return null;
        }
        String parentPath = path.substring(0, index);
        if (!parentPath.startsWith(TicketApiConstants.BASE_PATH)) {
            return null;
        }
        return new TicketApiResource(resourceResolver, parentPath, resourceType);
    }

    @Override
    public Iterator<Resource> listChildren() {
        return Collections.emptyIterator();
    }

    @Override
    public Iterable<Resource> getChildren() {
        return Collections::emptyIterator;
    }

    @Override
    public boolean hasChildren() {
        return false;
    }

    @Override
    public Resource getChild(String relPath) {
        return null;
    }

    @Override
    public String getResourceType() {
        return resourceType;
    }

    @Override
    public String getResourceSuperType() {
        return null;
    }

    @Override
    public ResourceMetadata getResourceMetadata() {
        return new ResourceMetadata();
    }

    @Override
    public ResourceResolver getResourceResolver() {
        return resourceResolver;
    }

    @Override
    public ValueMap getValueMap() {
        return ValueMap.EMPTY;
    }

    @Override
    public boolean isResourceType(String type) {
        return resourceType.equals(type);
    }

    @Override
    public <AdapterType> AdapterType adaptTo(Class<AdapterType> type) {
        return null;
    }
}
