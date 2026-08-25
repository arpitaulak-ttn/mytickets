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
package com.mytickets.core.api.dto;

import java.util.List;

/**
 * Comment list response.
 */
public final class CommentListResponse {

    private final List<CommentResponse> items;

    public CommentListResponse(List<CommentResponse> items) {
        this.items = items;
    }

    public List<CommentResponse> getItems() {
        return items;
    }
}
