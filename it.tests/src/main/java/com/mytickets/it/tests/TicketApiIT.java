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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;

import org.apache.sling.testing.clients.ClientException;
import org.apache.sling.testing.clients.SlingHttpResponse;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import com.adobe.cq.testing.client.CQClient;
import com.adobe.cq.testing.junit.rules.CQAuthorPublishClassRule;
import com.adobe.cq.testing.junit.rules.CQRule;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Integration tests for the ticket REST API on Publish ({@code localhost:4503}).
 *
 * <p>Prerequisites:
 * <ul>
 *   <li>AEM SDK Author and Publish running locally</li>
 *   <li>Project deployed to Publish ({@code mvn clean install -PautoInstallSinglePackagePublish})</li>
 *   <li>Seed users {@code admin} and {@code agent1} present on Publish</li>
 * </ul>
 */
public class TicketApiIT {

  private static final String ASSIGNED_TO = "agent1";

  @ClassRule
  public static final CQAuthorPublishClassRule cqBaseClassRule = new CQAuthorPublishClassRule();

  @Rule
  public CQRule cqRule = new CQRule(cqBaseClassRule.publishRule);

  private static CQClient publishClient;

  @BeforeClass
  public static void beforeClass() {
    publishClient = cqBaseClassRule.publishRule.getAdminClient(CQClient.class);
  }

  @Test
  public void createTicketReturns201AndPersists() throws Exception {
    String title = TicketApiHttpSupport.uniqueTitle("Create ticket");
    JsonNode created = TicketApiHttpSupport.createTicket(
        publishClient, title, "Integration test description", "HIGH", ASSIGNED_TO);

    assertTrue(created.get("id").asText().startsWith("ticket-"));
    assertEquals(title, created.get("title").asText());
    assertEquals("Open", created.get("status").asText());
    assertEquals("HIGH", created.get("priority").asText());
    assertEquals(ASSIGNED_TO, created.get("assignedTo").asText());
    assertEquals("admin", created.get("createdBy").asText());
    assertNotNull(created.get("createdAt").asText());
    assertNotNull(created.get("updatedAt").asText());

    JsonNode retrieved = TicketApiHttpSupport.getTicket(publishClient, created.get("id").asText());
    assertEquals(title, retrieved.get("title").asText());
    assertEquals("Integration test description", retrieved.get("description").asText());
  }

  @Test
  public void createTicketAllowsOptionalAssignedTo() throws Exception {
    JsonNode created = TicketApiHttpSupport.createTicket(
        publishClient,
        TicketApiHttpSupport.uniqueTitle("No assignee"),
        "Description",
        "LOW");
    assertTrue(created.get("assignedTo").isNull());
  }

  @Test
  public void retrieveTicketReturns404ForMissingTicket() throws Exception {
    SlingHttpResponse response = publishClient.doGet(
        TicketApiHttpSupport.ticketPath("ticket-does-not-exist"), 404);
    assertEquals("TICKET_NOT_FOUND", TicketApiHttpSupport.errorCode(response));
  }

  @Test
  public void listTicketsReturnsSummariesWithoutDescription() throws Exception {
    String title = TicketApiHttpSupport.uniqueTitle("List ticket");
    JsonNode created = TicketApiHttpSupport.createTicket(
        publishClient, title, "Hidden in list", "MEDIUM");

    JsonNode list = TicketApiHttpSupport.listTickets(publishClient, title, null);
    assertTrue(list.get("items").isArray());
    assertFalse(list.get("items").isEmpty());
    JsonNode first = list.get("items").get(0);
    assertEquals(created.get("id").asText(), first.get("id").asText());
    assertFalse(first.has("description"));
  }

  @Test
  public void updateTicketFieldsReturns200() throws Exception {
    String title = TicketApiHttpSupport.uniqueTitle("Update ticket");
    JsonNode created = TicketApiHttpSupport.createTicket(
        publishClient, title, "Original description", "LOW");

    JsonNode updated = TicketApiHttpSupport.updateTicket(
        publishClient,
        created.get("id").asText(),
        """
        {
          "title": "Updated title",
          "description": "Updated description",
          "priority": "CRITICAL",
          "assignedTo": "agent1"
        }
        """);

    assertEquals("Updated title", updated.get("title").asText());
    assertEquals("Updated description", updated.get("description").asText());
    assertEquals("CRITICAL", updated.get("priority").asText());
    assertEquals("agent1", updated.get("assignedTo").asText());
    assertEquals("Open", updated.get("status").asText());
  }

  @Test
  public void patchRejectsStatusChange() throws Exception {
    JsonNode created = TicketApiHttpSupport.createTicket(
        publishClient,
        TicketApiHttpSupport.uniqueTitle("Patch status rejected"),
        "Description",
        "MEDIUM");

    SlingHttpResponse response = TicketApiHttpSupport.patchJson(
        publishClient,
        TicketApiHttpSupport.ticketPath(created.get("id").asText()),
        """
        {
          "status": "Closed"
        }
        """,
        400);

    assertEquals("VALIDATION_ERROR", TicketApiHttpSupport.errorCode(response));
    assertEquals("Open", TicketApiHttpSupport.getTicket(publishClient, created.get("id").asText())
        .get("status").asText());
  }

  @Test
  public void addAndRetrieveComments() throws Exception {
    JsonNode created = TicketApiHttpSupport.createTicket(
        publishClient,
        TicketApiHttpSupport.uniqueTitle("Comment ticket"),
        "Description",
        "MEDIUM");

    String ticketId = created.get("id").asText();
    JsonNode comment = TicketApiHttpSupport.createComment(
        publishClient, ticketId, "Reproduced on Publish");

    assertTrue(comment.get("id").asText().startsWith("comment-"));
    assertEquals(ticketId, comment.get("ticketId").asText());
    assertEquals("Reproduced on Publish", comment.get("message").asText());
    assertEquals("admin", comment.get("createdBy").asText());

    JsonNode comments = TicketApiHttpSupport.listComments(publishClient, ticketId);
    assertEquals(1, comments.get("items").size());
    assertEquals(comment.get("id").asText(), comments.get("items").get(0).get("id").asText());
  }

  @Test
  public void searchByKeywordIsCaseInsensitive() throws Exception {
    String keyword = TicketApiHttpSupport.uniqueTitle("SearchAlpha");
    TicketApiHttpSupport.createTicket(
        publishClient, keyword, "Find me in description", "LOW");

    JsonNode matches = TicketApiHttpSupport.listTickets(publishClient, "searchalpha", null);
    assertTrue(matches.get("items").size() >= 1);

    JsonNode noMatches = TicketApiHttpSupport.listTickets(
        publishClient, TicketApiHttpSupport.uniqueTitle("NoMatch"), null);
    assertEquals(0, noMatches.get("items").size());
  }

  @Test
  public void filterByStatusReturnsMatchingTickets() throws Exception {
    String title = TicketApiHttpSupport.uniqueTitle("Status filter");
    JsonNode created = TicketApiHttpSupport.createTicket(
        publishClient, title, "Description", "MEDIUM");
    String ticketId = created.get("id").asText();

    TicketApiHttpSupport.changeStatus(publishClient, ticketId, "In Progress", 200);

    JsonNode filtered = TicketApiHttpSupport.listTickets(publishClient, title, "In Progress");
    assertEquals(1, filtered.get("items").size());
    assertEquals(ticketId, filtered.get("items").get(0).get("id").asText());
    assertEquals("In Progress", filtered.get("items").get(0).get("status").asText());

    JsonNode noMatch = TicketApiHttpSupport.listTickets(publishClient, title, "Resolved");
    assertEquals(0, noMatch.get("items").size());
  }

  @Test
  public void combineSearchAndStatusFilter() throws Exception {
    String title = TicketApiHttpSupport.uniqueTitle("Combined filter");
    JsonNode created = TicketApiHttpSupport.createTicket(
        publishClient, title, "Combined filter description", "HIGH");
    String ticketId = created.get("id").asText();

    TicketApiHttpSupport.changeStatus(publishClient, ticketId, "In Progress", 200);

    JsonNode matches = TicketApiHttpSupport.listTickets(publishClient, title, "In Progress");
    assertEquals(1, matches.get("items").size());

    JsonNode wrongStatus = TicketApiHttpSupport.listTickets(publishClient, title, "Open");
    assertEquals(0, wrongStatus.get("items").size());
  }

  @Test
  public void invalidStatusFilterReturns400() throws Exception {
    SlingHttpResponse response = publishClient.doGet(
        TicketApiHttpSupport.BASE_PATH,
        TicketApiHttpSupport.listParams(null, "NotAStatus"),
        400);
    assertEquals("VALIDATION_ERROR", TicketApiHttpSupport.errorCode(response));
  }

  @Test
  public void createTicketRejectsInvalidPriority() throws Exception {
    SlingHttpResponse response = TicketApiHttpSupport.postJson(
        publishClient,
        TicketApiHttpSupport.BASE_PATH,
        """
        {
          "title": "Invalid priority",
          "description": "Description",
          "priority": "URGENT"
        }
        """,
        400);
    assertEquals("VALIDATION_ERROR", TicketApiHttpSupport.errorCode(response));
  }

  @Test
  public void updateTicketReturns404ForMissingTicket() throws Exception {
    SlingHttpResponse response = TicketApiHttpSupport.patchJson(
        publishClient,
        TicketApiHttpSupport.ticketPath("ticket-does-not-exist"),
        """
        {
          "title": "Updated title"
        }
        """,
        404);
    assertEquals("TICKET_NOT_FOUND", TicketApiHttpSupport.errorCode(response));
  }

  @Test
  public void updateClosedTicketFieldsSucceeds() throws Exception {
    JsonNode created = TicketApiHttpSupport.createTicket(
        publishClient,
        TicketApiHttpSupport.uniqueTitle("Closed field update"),
        "Description",
        "MEDIUM");
    String ticketId = created.get("id").asText();

    TicketApiHttpSupport.changeStatus(publishClient, ticketId, "In Progress", 200);
    TicketApiHttpSupport.changeStatus(publishClient, ticketId, "Resolved", 200);
    TicketApiHttpSupport.changeStatus(publishClient, ticketId, "Closed", 200);

    JsonNode updated = TicketApiHttpSupport.updateTicket(
        publishClient,
        ticketId,
        """
        {
          "title": "Updated after close",
          "description": "Still editable"
        }
        """);

    assertEquals("Closed", updated.get("status").asText());
    assertEquals("Updated after close", updated.get("title").asText());
    assertEquals("Still editable", updated.get("description").asText());
  }

  @Test
  public void statusChangeReturns404ForMissingTicket() throws Exception {
    SlingHttpResponse response = TicketApiHttpSupport.changeStatus(
        publishClient, "ticket-does-not-exist", "In Progress", 404);
    assertEquals("TICKET_NOT_FOUND", TicketApiHttpSupport.errorCode(response));
  }

  @Test
  public void createTicketRejectsMissingRequiredFields() throws Exception {
    SlingHttpResponse response = TicketApiHttpSupport.postJson(
        publishClient,
        TicketApiHttpSupport.BASE_PATH,
        """
        {
          "description": "Missing title",
          "priority": "HIGH"
        }
        """,
        400);
    assertEquals("VALIDATION_ERROR", TicketApiHttpSupport.errorCode(response));
  }

  @Test
  public void createTicketRejectsUnknownAssignee() throws Exception {
    SlingHttpResponse response = TicketApiHttpSupport.postJson(
        publishClient,
        TicketApiHttpSupport.BASE_PATH,
        """
        {
          "title": "Unknown assignee",
          "description": "Description",
          "priority": "HIGH",
          "assignedTo": "unknown-user-it-test"
        }
        """,
        404);
    assertEquals("USER_NOT_FOUND", TicketApiHttpSupport.errorCode(response));
  }

  @Test
  public void createTicketIgnoresClientCreatedBy() throws Exception {
    SlingHttpResponse response = TicketApiHttpSupport.postJson(
        publishClient,
        TicketApiHttpSupport.BASE_PATH,
        """
        {
          "title": "Server identity",
          "description": "Description",
          "priority": "HIGH",
          "createdBy": "agent1"
        }
        """,
        400);
    assertEquals("VALIDATION_ERROR", TicketApiHttpSupport.errorCode(response));
  }

  @Test
  public void createCommentRejectsEmptyMessage() throws Exception {
    JsonNode created = TicketApiHttpSupport.createTicket(
        publishClient,
        TicketApiHttpSupport.uniqueTitle("Empty comment"),
        "Description",
        "LOW");

    SlingHttpResponse response = TicketApiHttpSupport.postJson(
        publishClient,
        TicketApiHttpSupport.commentsPath(created.get("id").asText()),
        """
        {
          "message": "   "
        }
        """,
        400);
    assertEquals("VALIDATION_ERROR", TicketApiHttpSupport.errorCode(response));
  }

  @Test
  public void createCommentRejectsMissingTicket() throws Exception {
    SlingHttpResponse response = TicketApiHttpSupport.postJson(
        publishClient,
        TicketApiHttpSupport.commentsPath("ticket-does-not-exist"),
        """
        {
          "message": "No ticket"
        }
        """,
        404);
    assertEquals("TICKET_NOT_FOUND", TicketApiHttpSupport.errorCode(response));
  }

  @Test
  public void createCommentRejectsClientCreatedBy() throws Exception {
    JsonNode created = TicketApiHttpSupport.createTicket(
        publishClient,
        TicketApiHttpSupport.uniqueTitle("Comment identity"),
        "Description",
        "LOW");

    SlingHttpResponse response = TicketApiHttpSupport.postJson(
        publishClient,
        TicketApiHttpSupport.commentsPath(created.get("id").asText()),
        """
        {
          "message": "Comment",
          "createdBy": "agent1"
        }
        """,
        400);
    assertEquals("VALIDATION_ERROR", TicketApiHttpSupport.errorCode(response));
  }

  @Test
  public void validStatusTransitionsThroughApi() throws Exception {
    JsonNode ticket = TicketApiHttpSupport.createTicket(
        publishClient,
        TicketApiHttpSupport.uniqueTitle("Valid transitions"),
        "Description",
        "MEDIUM");
    String ticketId = ticket.get("id").asText();

    assertStatusChange(ticketId, "In Progress", "In Progress");
    assertStatusChange(ticketId, "Resolved", "Resolved");
    assertStatusChange(ticketId, "Closed", "Closed");
  }

  @Test
  public void openToCancelledIsValid() throws Exception {
    JsonNode ticket = TicketApiHttpSupport.createTicket(
        publishClient,
        TicketApiHttpSupport.uniqueTitle("Open to cancelled"),
        "Description",
        "MEDIUM");

    assertStatusChange(ticket.get("id").asText(), "Cancelled", "Cancelled");
  }

  @Test
  public void inProgressToCancelledIsValid() throws Exception {
    JsonNode ticket = TicketApiHttpSupport.createTicket(
        publishClient,
        TicketApiHttpSupport.uniqueTitle("Progress to cancelled"),
        "Description",
        "MEDIUM");
    String ticketId = ticket.get("id").asText();

    assertStatusChange(ticketId, "In Progress", "In Progress");
    assertStatusChange(ticketId, "Cancelled", "Cancelled");
  }

  @Test
  public void invalidTransitionsReturn409AndLeaveStatusUnchanged() throws Exception {
    assertInvalidTransition("Open", "Resolved");
    assertInvalidTransition("Open", "Closed");
    assertInvalidTransition("In Progress", "Open");
    assertInvalidTransition("In Progress", "Closed");
    assertInvalidTransition("Resolved", "Open");
    assertInvalidTransition("Resolved", "In Progress");
    assertInvalidTransition("Resolved", "Cancelled");
    assertInvalidTransition("Closed", "Open");
    assertInvalidTransition("Closed", "In Progress");
    assertInvalidTransition("Closed", "Resolved");
    assertInvalidTransition("Closed", "Cancelled");
    assertInvalidTransition("Cancelled", "Open");
    assertInvalidTransition("Cancelled", "In Progress");
    assertInvalidTransition("Cancelled", "Resolved");
    assertInvalidTransition("Cancelled", "Closed");
  }

  private void assertStatusChange(String ticketId, String requestedStatus, String expectedStatus)
      throws ClientException, IOException {
    JsonNode updated = TicketApiHttpSupport.parseJson(
        TicketApiHttpSupport.changeStatus(publishClient, ticketId, requestedStatus, 200));
    assertEquals(expectedStatus, updated.get("status").asText());
    assertEquals(expectedStatus, TicketApiHttpSupport.getTicket(publishClient, ticketId)
        .get("status").asText());
  }

  private void assertInvalidTransition(String currentStatus, String requestedStatus) throws Exception {
    String ticketId = createTicketInStatus(currentStatus);

    SlingHttpResponse response = TicketApiHttpSupport.changeStatus(
        publishClient, ticketId, requestedStatus, 409);
    assertEquals("INVALID_STATUS_TRANSITION", TicketApiHttpSupport.errorCode(response));
    assertEquals(currentStatus, TicketApiHttpSupport.getTicket(publishClient, ticketId)
        .get("status").asText());
  }

  private String createTicketInStatus(String targetStatus) throws Exception {
    JsonNode ticket = TicketApiHttpSupport.createTicket(
        publishClient,
        TicketApiHttpSupport.uniqueTitle("Status-" + targetStatus.replace(' ', '-')),
        "Description",
        "MEDIUM");
    String ticketId = ticket.get("id").asText();

    if ("Open".equals(targetStatus)) {
      return ticketId;
    }
    if ("In Progress".equals(targetStatus)) {
      TicketApiHttpSupport.changeStatus(publishClient, ticketId, "In Progress", 200);
      return ticketId;
    }
    if ("Resolved".equals(targetStatus)) {
      TicketApiHttpSupport.changeStatus(publishClient, ticketId, "In Progress", 200);
      TicketApiHttpSupport.changeStatus(publishClient, ticketId, "Resolved", 200);
      return ticketId;
    }
    if ("Closed".equals(targetStatus)) {
      TicketApiHttpSupport.changeStatus(publishClient, ticketId, "In Progress", 200);
      TicketApiHttpSupport.changeStatus(publishClient, ticketId, "Resolved", 200);
      TicketApiHttpSupport.changeStatus(publishClient, ticketId, "Closed", 200);
      return ticketId;
    }
    if ("Cancelled".equals(targetStatus)) {
      TicketApiHttpSupport.changeStatus(publishClient, ticketId, "Cancelled", 200);
      return ticketId;
    }
    throw new IllegalArgumentException("Unsupported status: " + targetStatus);
  }
}
