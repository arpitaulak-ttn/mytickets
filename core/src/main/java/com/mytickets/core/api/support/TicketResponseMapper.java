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
package com.mytickets.core.api.support;

import java.util.List;
import java.util.stream.Collectors;

import com.mytickets.core.api.dto.CommentListResponse;
import com.mytickets.core.api.dto.CommentResponse;
import com.mytickets.core.api.dto.TicketListResponse;
import com.mytickets.core.api.dto.TicketResponse;
import com.mytickets.core.api.dto.TicketSummaryResponse;
import com.mytickets.core.domain.Comment;
import com.mytickets.core.domain.Ticket;
import com.mytickets.core.services.dto.CommentListResult;
import com.mytickets.core.services.dto.TicketListResult;

/**
 * Maps domain models to API response DTOs.
 */
public final class TicketResponseMapper {

    private TicketResponseMapper() {
        // utility
    }

    public static TicketResponse toTicketResponse(Ticket ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getPriority().getValue(),
                ticket.getStatus().getValue(),
                ticket.getAssignedTo(),
                ticket.getCreatedBy(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt());
    }

    public static TicketSummaryResponse toTicketSummaryResponse(Ticket ticket) {
        return new TicketSummaryResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getPriority().getValue(),
                ticket.getStatus().getValue(),
                ticket.getAssignedTo(),
                ticket.getCreatedBy(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt());
    }

    public static TicketListResponse toTicketListResponse(TicketListResult result) {
        List<TicketSummaryResponse> items = result.getItems().stream()
                .map(TicketResponseMapper::toTicketSummaryResponse)
                .collect(Collectors.toList());
        return new TicketListResponse(items);
    }

    public static CommentResponse toCommentResponse(Comment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getTicketId(),
                comment.getMessage(),
                comment.getCreatedBy(),
                comment.getCreatedAt());
    }

    public static CommentListResponse toCommentListResponse(CommentListResult result) {
        List<CommentResponse> items = result.getItems().stream()
                .map(TicketResponseMapper::toCommentResponse)
                .collect(Collectors.toList());
        return new CommentListResponse(items);
    }
}
