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
package com.mytickets.it.tests;

import org.apache.sling.testing.clients.ClientException;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import com.adobe.cq.testing.client.CQClient;
import com.adobe.cq.testing.junit.rules.CQAuthorPublishClassRule;
import com.adobe.cq.testing.junit.rules.CQRule;

/**
 * Verifies ticket UI pages resolve on Publish using both repository and mapped short URLs.
 */
public class TicketPageUrlIT {

    @ClassRule
    public static final CQAuthorPublishClassRule cqBaseClassRule = new CQAuthorPublishClassRule();

    @Rule
    public CQRule cqRule = new CQRule(cqBaseClassRule.publishRule);

    private static CQClient publishClient;

    @BeforeClass
    public static void beforeClass() throws ClientException {
        publishClient = cqBaseClassRule.publishRule.getAdminClient(CQClient.class);
    }

    @Test
    public void repositoryTicketListPageResolvesOnPublish() throws ClientException {
        publishClient.doGet("/content/mytickets/us/en/tickets.html", 200);
    }

    @Test
    public void shortTicketListPageResolvesOnPublish() throws ClientException {
        publishClient.doGet("/us/en/tickets.html", 200);
    }

    @Test
    public void shortTicketDetailPageResolvesOnPublish() throws ClientException {
        publishClient.doGet("/us/en/tickets/detail.html", 200);
    }

    @Test
    public void shortTicketCreatePageResolvesOnPublish() throws ClientException {
        publishClient.doGet("/us/en/tickets/create.html", 200);
    }
}
