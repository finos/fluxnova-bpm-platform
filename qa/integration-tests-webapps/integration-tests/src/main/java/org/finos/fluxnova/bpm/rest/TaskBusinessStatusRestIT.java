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
import org.finos.fluxnova.bpm.BpmPlatform;
import org.finos.fluxnova.bpm.engine.TaskService;
import org.finos.fluxnova.bpm.engine.task.Task;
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

    TaskService taskService = BpmPlatform.getDefaultProcessEngine().getTaskService();
    taskId = UUID.randomUUID().toString();
    Task task = taskService.newTask(taskId);
    taskService.saveTask(task);
  }

  @AfterEach
  public void deleteTask() {
    if (taskId != null) {
      BpmPlatform.getDefaultProcessEngine().getTaskService().deleteTask(taskId);
      taskId = null;
    }
  }

  @Test
  public void shouldSetAndTrimBusinessStatusThroughRest() {
    TaskService taskService = BpmPlatform.getDefaultProcessEngine().getTaskService();
    HttpResponse<String> response = updateBusinessStatus("  Approved  ");

    assertEquals(204, response.getStatus());
    assertEquals("Approved", findTask(taskService).getBusinessStatus());
  }

  @Test
  public void shouldClearBusinessStatusThroughRest() {
    TaskService taskService = BpmPlatform.getDefaultProcessEngine().getTaskService();
    taskService.setBusinessStatus(taskId, "Approved");

    HttpResponse<String> response = updateBusinessStatus(null);

    assertEquals(204, response.getStatus());
    assertNull(findTask(taskService).getBusinessStatus());
  }

  @Test
  public void shouldReturnBadRequestForEmptyBusinessStatusWithoutChangingExistingValue() {
    assertInvalidStatusIsRejectedAndExistingValuePreserved("");
  }

  @Test
  public void shouldReturnBadRequestForWhitespaceBusinessStatusWithoutChangingExistingValue() {
    assertInvalidStatusIsRejectedAndExistingValuePreserved("   ");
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

  private void assertInvalidStatusIsRejectedAndExistingValuePreserved(String invalidStatus) {
    TaskService taskService = BpmPlatform.getDefaultProcessEngine().getTaskService();
    taskService.setBusinessStatus(taskId, "Approved");

    HttpResponse<String> response = updateBusinessStatus(invalidStatus);

    assertEquals(400, response.getStatus());
    assertEquals("Approved", findTask(taskService).getBusinessStatus());
  }

  private Task findTask(TaskService taskService) {
    return taskService.createTaskQuery().taskId(taskId).singleResult();
  }
}
