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

import static org.junit.Assert.assertEquals;

import java.net.URI;

import org.apache.sling.testing.clients.ClientException;
import org.apache.sling.testing.clients.SlingHttpResponse;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Test;

import com.adobe.cq.testing.client.CQClient;
import com.adobe.cq.testing.junit.rules.CQAuthorPublishClassRule;

/**
 * Integration tests for ticket API authentication and authorization on Publish.
 */
public class TicketApiAuthIT {

  @ClassRule
  public static final CQAuthorPublishClassRule cqBaseClassRule = new CQAuthorPublishClassRule();

  private static CQClient adminClient;
  private static URI publishUri;

  @BeforeClass
  public static void beforeClass() throws ClientException {
    adminClient = cqBaseClassRule.publishRule.getAdminClient(CQClient.class);
    publishUri = adminClient.getUrl();
  }

  @Test
  public void anonymousGetReturns401() throws Exception {
    CQClient anonymousClient = new CQClient(publishUri, null, null);
    SlingHttpResponse response = TicketApiHttpSupport.get(anonymousClient, TicketApiHttpSupport.BASE_PATH, 401);
    assertEquals("UNAUTHORIZED", TicketApiHttpSupport.errorCode(response));
  }

  @Test
  public void ticketUserCanListTickets() throws Exception {
    TicketApiHttpSupport.createTicket(
        adminClient,
        TicketApiHttpSupport.uniqueTitle("Readable by ticketuser"),
        "Description",
        "LOW");

    CQClient ticketUserClient = new CQClient(publishUri, "ticketuser", "ticketuser");
    TicketApiHttpSupport.get(ticketUserClient, TicketApiHttpSupport.BASE_PATH, 200);
  }

  @Test
  public void ticketUserCannotCreateTickets() throws Exception {
    CQClient ticketUserClient = new CQClient(publishUri, "ticketuser", "ticketuser");
    SlingHttpResponse response = TicketApiHttpSupport.postJson(
        ticketUserClient,
        TicketApiHttpSupport.BASE_PATH,
        """
        {
          "title": "Forbidden create",
          "description": "Description",
          "priority": "LOW"
        }
        """,
        403);
    assertEquals("FORBIDDEN", TicketApiHttpSupport.errorCode(response));
  }

  @Test
  public void createTicketDerivesCreatedByFromAuthenticatedUser() throws Exception {
    CQClient agentClient = new CQClient(publishUri, "agent1", "agent1");
    SlingHttpResponse response = TicketApiHttpSupport.postJson(
        agentClient,
        TicketApiHttpSupport.BASE_PATH,
        """
        {
          "title": "%s",
          "description": "Description",
          "priority": "MEDIUM"
        }
        """.formatted(TicketApiHttpSupport.uniqueTitle("Agent created")),
        201);
    assertEquals("agent1", TicketApiHttpSupport.parseJson(response).get("createdBy").asText());
  }

  @Test
  public void createTicketRejectsNonAgentAssignee() throws Exception {
    SlingHttpResponse response = TicketApiHttpSupport.postJson(
        adminClient,
        TicketApiHttpSupport.BASE_PATH,
        """
        {
          "title": "Invalid assignee",
          "description": "Description",
          "priority": "HIGH",
          "assignedTo": "ticketuser"
        }
        """,
        400);
    assertEquals("VALIDATION_ERROR", TicketApiHttpSupport.errorCode(response));
  }
}
