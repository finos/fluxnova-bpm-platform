/*
 * Copyright 2025 FINOS
 *
 * The source files in this repository are made available under the Apache License Version 2.0.
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package org.finos.fluxnova.bpm.integrationtest.functional.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import java.util.Objects;
import org.finos.fluxnova.bpm.engine.authorization.Authorization;
import org.finos.fluxnova.bpm.engine.authorization.Permissions;
import org.finos.fluxnova.bpm.engine.authorization.Resources;
import org.finos.fluxnova.bpm.engine.history.HistoricTaskInstance;
import org.finos.fluxnova.bpm.engine.history.UserOperationLogEntry;
import org.finos.fluxnova.bpm.engine.runtime.ProcessInstance;
import org.finos.fluxnova.bpm.engine.task.Task;
import org.finos.fluxnova.bpm.integrationtest.util.AbstractFoxPlatformIntegrationTest;
import org.jboss.arquillian.container.test.api.Deployment;
import org.jboss.arquillian.junit5.ArquillianExtension;
import org.jboss.shrinkwrap.api.asset.StringAsset;
import org.jboss.shrinkwrap.api.spec.WebArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(ArquillianExtension.class)
public class TaskBusinessStatusIntegrationTest extends AbstractFoxPlatformIntegrationTest {

  private static final String PROCESS_KEY = "businessStatusIntegrationProcess";
  private static final String USER_ID = "businessStatusTestUser";
  private static final String BPMN = """
      <?xml version="1.0" encoding="UTF-8"?>
      <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
          xmlns:fluxnova="http://fluxnova.finos.org/schema/1.0/bpmn" targetNamespace="Examples">
        <process id="businessStatusIntegrationProcess" isExecutable="true" fluxnova:historyTimeToLive="P180D">
          <startEvent id="start" />
          <sequenceFlow id="toTask" sourceRef="start" targetRef="task" />
          <userTask id="task" fluxnova:businessStatus="  UNAPPROVED  " />
          <sequenceFlow id="toEnd" sourceRef="task" targetRef="end" />
          <endEvent id="end" />
        </process>
      </definitions>
      """;

  @Deployment
  public static WebArchive createProcessApplication() {
    return initWebArchiveDeployment("business-status-test.war")
        .addAsResource(new StringAsset(BPMN), "business-status.bpmn20.xml");
  }

  @Test
  public void shouldInitializeUpdateAndAuditBusinessStatus() {
    ProcessInstance instance = runtimeService.startProcessInstanceByKey(PROCESS_KEY);
    Authorization authorization = null;
    try {
      Task task = taskService.createTaskQuery().processInstanceId(instance.getId()).singleResult();
      assertNotNull(task);
      String taskId = task.getId();
      assertStatus(taskId, "UNAPPROVED");

      authorization = processEngine.getAuthorizationService().createNewAuthorization(Authorization.AUTH_TYPE_GRANT);
      authorization.setUserId(USER_ID);
      authorization.setResource(Resources.TASK);
      authorization.setResourceId(taskId);
      authorization.addPermission(Permissions.ALL);
      processEngine.getAuthorizationService().saveAuthorization(authorization);

      identityService.setAuthenticatedUserId(USER_ID);
      try {
        taskService.setBusinessStatus(taskId, "  Approved  ");
      } finally {
        identityService.clearAuthentication();
      }
      assertStatus(taskId, "Approved");
      assertOperation(taskId, UserOperationLogEntry.OPERATION_TYPE_SET_BUSINESS_STATUS, "UNAPPROVED", "Approved", 1);
      assertEquals(1, taskService.createTaskQuery().taskId(taskId).taskBusinessStatus("approved").count());
      assertEquals(1, historyService.createHistoricTaskInstanceQuery()
          .taskId(taskId).taskBusinessStatus("approved").count());

      task = taskService.createTaskQuery().taskId(taskId).singleResult();
      task.setBusinessStatus("  Rejected  ");
      identityService.setAuthenticatedUserId(USER_ID);
      try {
        taskService.saveTask(task);
      } finally {
        identityService.clearAuthentication();
      }
      assertStatus(taskId, "Rejected");
      assertOperation(taskId, UserOperationLogEntry.OPERATION_TYPE_UPDATE, "Approved", "Rejected", 1);

      identityService.setAuthenticatedUserId(USER_ID);
      try {
        taskService.setBusinessStatus(taskId, "  ");
      } finally {
        identityService.clearAuthentication();
      }
      assertStatus(taskId, null);
      assertOperation(taskId, UserOperationLogEntry.OPERATION_TYPE_SET_BUSINESS_STATUS, "Rejected", null, 2);

      identityService.setAuthenticatedUserId(USER_ID);
      try {
        taskService.setBusinessStatus(taskId, null);
      } finally {
        identityService.clearAuthentication();
      }
      assertStatus(taskId, null);
      assertOperation(taskId, UserOperationLogEntry.OPERATION_TYPE_SET_BUSINESS_STATUS, "Rejected", null, 2);
    } finally {
      identityService.clearAuthentication();
      if (authorization != null && authorization.getId() != null) {
        processEngine.getAuthorizationService().deleteAuthorization(authorization.getId());
      }
      runtimeService.deleteProcessInstance(instance.getId(), "test finished");
      historyService.deleteHistoricProcessInstance(instance.getId());
    }
  }

  @Test
  public void shouldCreateStandaloneTaskWithBusinessStatusAndAudit() {
    Authorization authorization = processEngine.getAuthorizationService()
        .createNewAuthorization(Authorization.AUTH_TYPE_GRANT);
    authorization.setUserId(USER_ID);
    authorization.setResource(Resources.TASK);
    authorization.setResourceId(Authorization.ANY);
    authorization.addPermission(Permissions.CREATE);
    processEngine.getAuthorizationService().saveAuthorization(authorization);
    Task task = null;
    try {
      identityService.setAuthenticatedUserId(USER_ID);
      try {
        task = taskService.newTask();
        task.setBusinessStatus("  Approved  ");
        taskService.saveTask(task);
      } finally {
        identityService.clearAuthentication();
      }
      assertStatus(task.getId(), "Approved");
      assertOperation(task.getId(), UserOperationLogEntry.OPERATION_TYPE_CREATE, null, "Approved", 1);
    } finally {
      identityService.clearAuthentication();
      if (task != null && task.getId() != null
          && taskService.createTaskQuery().taskId(task.getId()).singleResult() != null) {
        taskService.deleteTask(task.getId(), true);
      }
      processEngine.getAuthorizationService().deleteAuthorization(authorization.getId());
    }
  }

  private void assertStatus(String taskId, String expected) {
    Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
    HistoricTaskInstance historicTask = historyService.createHistoricTaskInstanceQuery().taskId(taskId).singleResult();
    assertNotNull(task);
    assertNotNull(historicTask);
    assertEquals(expected, task.getBusinessStatus());
    assertEquals(expected, historicTask.getBusinessStatus());
  }

  private void assertOperation(String taskId, String operation, String oldValue, String newValue, int expectedCount) {
    List<UserOperationLogEntry> entries = historyService.createUserOperationLogQuery()
        .taskId(taskId).operationType(operation).property("businessStatus").list();
    assertEquals(expectedCount, entries.size());
    long matches = entries.stream()
        .filter(entry -> Objects.equals(oldValue, entry.getOrgValue()))
        .filter(entry -> Objects.equals(newValue, entry.getNewValue()))
        .count();
    assertEquals(1, matches);
  }
}
