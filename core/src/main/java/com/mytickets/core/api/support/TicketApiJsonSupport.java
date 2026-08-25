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

import java.io.IOException;
import java.io.InputStream;
import java.io.Writer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * JSON serialization for the ticket API.
 */
public final class TicketApiJsonSupport {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private TicketApiJsonSupport() {
        // utility
    }

    public static JsonNode readTree(InputStream inputStream) throws IOException {
        return MAPPER.readTree(inputStream);
    }

    public static void writeValue(Writer writer, Object value) throws IOException {
        MAPPER.writeValue(writer, value);
    }
}
