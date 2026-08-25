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
package com.mytickets.core.services.dto;

/**
 * Partial field update for a ticket. Only fields explicitly set are applied.
 */
public final class UpdateTicketRequest {

    private final String title;
    private final String description;
    private final String priority;
    private final String assignedTo;
    private final boolean titleSet;
    private final boolean descriptionSet;
    private final boolean prioritySet;
    private final boolean assignedToSet;

    private UpdateTicketRequest(Builder builder) {
        this.title = builder.title;
        this.description = builder.description;
        this.priority = builder.priority;
        this.assignedTo = builder.assignedTo;
        this.titleSet = builder.titleSet;
        this.descriptionSet = builder.descriptionSet;
        this.prioritySet = builder.prioritySet;
        this.assignedToSet = builder.assignedToSet;
    }

    public static Builder builder() {
        return new Builder();
    }

    public boolean isTitleSet() {
        return titleSet;
    }

    public String getTitle() {
        return title;
    }

    public boolean isDescriptionSet() {
        return descriptionSet;
    }

    public String getDescription() {
        return description;
    }

    public boolean isPrioritySet() {
        return prioritySet;
    }

    public String getPriority() {
        return priority;
    }

    public boolean isAssignedToSet() {
        return assignedToSet;
    }

    public String getAssignedTo() {
        return assignedTo;
    }

    public static final class Builder {

        private String title;
        private String description;
        private String priority;
        private String assignedTo;
        private boolean titleSet;
        private boolean descriptionSet;
        private boolean prioritySet;
        private boolean assignedToSet;

        public Builder title(String title) {
            this.title = title;
            this.titleSet = true;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            this.descriptionSet = true;
            return this;
        }

        public Builder priority(String priority) {
            this.priority = priority;
            this.prioritySet = true;
            return this;
        }

        public Builder assignedTo(String assignedTo) {
            this.assignedTo = assignedTo;
            this.assignedToSet = true;
            return this;
        }

        public UpdateTicketRequest build() {
            return new UpdateTicketRequest(this);
        }
    }
}
