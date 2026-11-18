/*
 * Copyright 2025 FINOS
 *
 * The source files in this repository are made available under the Apache License Version 2.0.
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package org.finos.fluxnova.bpm.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import kong.unirest.HttpResponse;
import kong.unirest.Unirest;
import org.finos.fluxnova.bpm.AbstractWebIntegrationTest;
import kong.unirest.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class TaskBusinessStatusRestIT extends AbstractWebIntegrationTest {

  private static final String TASK_PATH = "engine/default/task";

  private String taskId;

  @BeforeEach
  public void createClient() throws Exception {
    preventRaceConditions();
    createClient(getRestCtxPath());

    taskId = UUID.randomUUID().toString();
    HttpResponse<String> response = Unirest.post(appBasePath + TASK_PATH + "/create")
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .body(Collections.singletonMap("id", taskId))
        .asString();
    assertEquals(204, response.getStatus());
  }

  @AfterEach
  public void deleteTask() {
    if (taskId != null) {
      HttpResponse<String> response = Unirest.delete(appBasePath + TASK_PATH + "/" + taskId).asString();
      assertEquals(204, response.getStatus());
      taskId = null;
    }
  }

  @Test
  public void shouldSetAndTrimBusinessStatusThroughRest() {
    HttpResponse<String> response = updateBusinessStatus("  Approved  ");

    assertEquals(204, response.getStatus());
    assertEquals("Approved", getBusinessStatus());
  }

  @Test
  public void shouldClearBusinessStatusThroughRest() {
    updateBusinessStatus("Approved");

    HttpResponse<String> response = updateBusinessStatus(null);

    assertEquals(204, response.getStatus());
    assertNull(getBusinessStatus());
  }

  @Test
  public void shouldClearBusinessStatusForEmptyValueThroughRest() {
    assertStatusIsClearedForValue("");
  }

  @Test
  public void shouldClearBusinessStatusForWhitespaceValueThroughRest() {
    assertStatusIsClearedForValue("   ");
  }

  private String businessStatusUrl() {
    return appBasePath + TASK_PATH + "/" + taskId + "/business-status";
  }

  private HttpResponse<String> updateBusinessStatus(String businessStatus) {
    Map<String, String> requestBody = Collections.singletonMap("businessStatus", businessStatus);
    return Unirest.put(businessStatusUrl())
        .header("Accept", "application/json")
        .header("Content-Type", "application/json")
        .body(requestBody)
        .asString();
  }

  private void assertStatusIsClearedForValue(String emptyStatus) {
    updateBusinessStatus("Approved");

    HttpResponse<String> response = updateBusinessStatus(emptyStatus);

    assertEquals(204, response.getStatus());
    assertNull(getBusinessStatus());
  }

  private String getBusinessStatus() {
    HttpResponse<JsonNode> response = Unirest.get(appBasePath + TASK_PATH + "/" + taskId)
        .header("Accept", "application/json")
        .asJson();
    assertEquals(200, response.getStatus());
    Object businessStatus = response.getBody().getObject().opt("businessStatus");
    return businessStatus == null || response.getBody().getObject().isNull("businessStatus")
        ? null
        : businessStatus.toString();
  }
}
