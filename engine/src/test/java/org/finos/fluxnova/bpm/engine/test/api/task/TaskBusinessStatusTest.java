/*
 * Copyright 2025 FINOS
 *
 * The source files in this repository are made available under the Apache License Version 2.0.
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package org.finos.fluxnova.bpm.engine.test.api.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.finos.fluxnova.bpm.engine.history.UserOperationLogEntry.OPERATION_TYPE_SET_BUSINESS_STATUS;
import static org.finos.fluxnova.bpm.engine.impl.persistence.entity.TaskEntity.BUSINESS_STATUS;

import java.util.List;

import org.finos.fluxnova.bpm.engine.ProcessEngineConfiguration;
import org.finos.fluxnova.bpm.engine.SuspendedEntityInteractionException;
import org.finos.fluxnova.bpm.engine.exception.NullValueException;
import org.finos.fluxnova.bpm.engine.history.HistoricTaskInstance;
import org.finos.fluxnova.bpm.engine.history.UserOperationLogEntry;
import org.finos.fluxnova.bpm.engine.history.UserOperationLogQuery;
import org.finos.fluxnova.bpm.engine.runtime.ProcessInstance;
import org.finos.fluxnova.bpm.engine.task.Task;
import org.finos.fluxnova.bpm.engine.test.Deployment;
import org.finos.fluxnova.bpm.engine.test.RequiredHistoryLevel;
import org.finos.fluxnova.bpm.engine.test.util.PluggableProcessEngineTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@RequiredHistoryLevel(ProcessEngineConfiguration.HISTORY_FULL)
public class TaskBusinessStatusTest extends PluggableProcessEngineTest {

  private static final String ONE_TASK_PROCESS =
      "org/finos/fluxnova/bpm/engine/test/history/oneTaskProcess.bpmn20.xml";

  @BeforeEach
  public void setAuthenticatedUser() {
    identityService.setAuthenticatedUserId("demo");
  }

  @AfterEach
  public void clearAuthenticatedUser() {
    identityService.clearAuthentication();
  }

  @Test
  public void shouldCreateStandaloneTaskWithBusinessStatusAndLogCreation() {
    Task task = taskService.newTask();
    task.setBusinessStatus("  Approved  ");
    try {
      taskService.saveTask(task);
      assertBusinessStatus(task.getId(), "Approved");

      List<UserOperationLogEntry> entries = historyService.createUserOperationLogQuery()
          .taskId(task.getId())
          .operationType(UserOperationLogEntry.OPERATION_TYPE_CREATE)
          .property(BUSINESS_STATUS)
          .list();
      assertThat(entries).hasSize(1);
      assertOperation(entries.get(0), null, "Approved");
    } finally {
      taskService.deleteTask(task.getId(), true);
    }
  }

  @Test
  @Deployment(resources = ONE_TASK_PROCESS)
  public void shouldSetUpdateAndRemoveBusinessStatusAndLogEachChange() {
    Task task = startOneTaskProcess();

    taskService.setBusinessStatus(task.getId(), "  Approved  ");
    assertBusinessStatus(task.getId(), "Approved");

    taskService.setBusinessStatus(task.getId(), "Rejected");
    assertBusinessStatus(task.getId(), "Rejected");

    taskService.setBusinessStatus(task.getId(), null);
    assertBusinessStatus(task.getId(), null);

    List<UserOperationLogEntry> entries = businessStatusOperations(task.getId()).list();
    assertThat(entries).hasSize(3);
    assertOperation(entries.get(0), null, "Approved");
    assertOperation(entries.get(1), "Approved", "Rejected");
    assertOperation(entries.get(2), "Rejected", null);
  }

  @Test
  @Deployment(resources = ONE_TASK_PROCESS)
  public void shouldTrimStatusSetThroughTaskEntity() {
    Task task = startOneTaskProcess();

    task.setBusinessStatus("  IGO  ");
    taskService.saveTask(task);

    assertBusinessStatus(task.getId(), "IGO");
  }

  @Test
  @Deployment(resources = ONE_TASK_PROCESS)
  public void shouldLogBusinessStatusChangesThroughSaveTaskAsUpdates() {
    Task task = startOneTaskProcess();
    task.setBusinessStatus("  Approved  ");
    taskService.saveTask(task);
    assertBusinessStatus(task.getId(), "Approved");

    task = taskService.createTaskQuery().taskId(task.getId()).singleResult();
    task.setBusinessStatus(" ");
    taskService.saveTask(task);
    assertBusinessStatus(task.getId(), null);

    List<UserOperationLogEntry> entries = historyService.createUserOperationLogQuery()
        .taskId(task.getId())
        .operationType(UserOperationLogEntry.OPERATION_TYPE_UPDATE)
        .property(BUSINESS_STATUS)
        .orderByTimestamp()
        .asc()
        .list();
    assertThat(entries).hasSize(2);
    assertOperation(entries.get(0), null, "Approved");
    assertOperation(entries.get(1), "Approved", null);
  }

  @Test
  public void shouldInitializeBusinessStatusFromFluxnovaBpmnNamespace() {
    assertBusinessStatusFromBpmn("fluxnova", "http://fluxnova.finos.org/schema/1.0/bpmn", "  Approved  ", "Approved");
  }

  @Test
  public void shouldTreatEmptyBpmnBusinessStatusAsUnset() {
    assertBusinessStatusFromBpmn("fluxnova", "http://fluxnova.finos.org/schema/1.0/bpmn", "", null);
  }

  @Test
  public void shouldTreatWhitespaceBpmnBusinessStatusAsUnset() {
    assertBusinessStatusFromBpmn("fluxnova", "http://fluxnova.finos.org/schema/1.0/bpmn", "   ", null);
  }

  @Test
  @Deployment(resources = ONE_TASK_PROCESS)
  public void shouldTreatEmptyAndWhitespaceStatusAsClearingTheValue() {
    Task task = startOneTaskProcess();
    taskService.setBusinessStatus(task.getId(), "Approved");

    taskService.setBusinessStatus(task.getId(), "");
    assertBusinessStatus(task.getId(), null);
    assertThat(businessStatusOperations(task.getId()).count()).isEqualTo(2);

    taskService.setBusinessStatus(task.getId(), "   ");
    assertBusinessStatus(task.getId(), null);
    assertThat(businessStatusOperations(task.getId()).count()).isEqualTo(2);
  }

  @Test
  @Deployment(resources = ONE_TASK_PROCESS)
  public void shouldRejectBusinessStatusChangesForSuspendedTask() {
    Task task = startOneTaskProcess();
    taskService.setBusinessStatus(task.getId(), "Approved");
    runtimeService.suspendProcessInstanceById(task.getProcessInstanceId());

    assertThatThrownBy(() -> taskService.setBusinessStatus(task.getId(), "Rejected"))
        .isInstanceOf(SuspendedEntityInteractionException.class);
    assertThatThrownBy(() -> taskService.setBusinessStatus(task.getId(), null))
        .isInstanceOf(SuspendedEntityInteractionException.class);

    assertBusinessStatus(task.getId(), "Approved");
    assertThat(businessStatusOperations(task.getId()).count()).isEqualTo(1);
  }

  @Test
  @Deployment(resources = ONE_TASK_PROCESS)
  public void shouldKeepBusinessStatusInHistoryWhenTaskCompletes() {
    Task task = startOneTaskProcess();
    taskService.setBusinessStatus(task.getId(), "NIGO");
    taskService.complete(task.getId());

    HistoricTaskInstance historicTask = historyService.createHistoricTaskInstanceQuery()
        .taskId(task.getId())
        .singleResult();
    assertThat(historicTask.getBusinessStatus()).isEqualTo("NIGO");
  }

  @Test
  @Deployment(resources = ONE_TASK_PROCESS)
  public void shouldFilterHistoricTasksByBusinessStatusCaseInsensitively() {
    Task approvedTask = startOneTaskProcess();
    Task rejectedTask = startOneTaskProcess();
    taskService.setBusinessStatus(approvedTask.getId(), "Approved");
    taskService.setBusinessStatus(rejectedTask.getId(), "Rejected");

    List<HistoricTaskInstance> historicTasks = historyService.createHistoricTaskInstanceQuery()
        .taskBusinessStatus("approved")
        .list();

    assertThat(historicTasks)
        .extracting(HistoricTaskInstance::getId)
        .containsExactly(approvedTask.getId());
  }

  @Test
  @Deployment(resources = ONE_TASK_PROCESS)
  public void shouldReturnNoHistoricTasksForUnmatchedBusinessStatus() {
    Task task = startOneTaskProcess();
    taskService.setBusinessStatus(task.getId(), "Approved");

    assertThat(historyService.createHistoricTaskInstanceQuery()
        .taskBusinessStatus("missing")
        .count()).isZero();
  }

  @Test
  @Deployment(resources = ONE_TASK_PROCESS)
  public void shouldRejectNullHistoricBusinessStatusFilter() {
    assertThatThrownBy(() -> historyService.createHistoricTaskInstanceQuery().taskBusinessStatus(null))
        .isInstanceOf(NullValueException.class);
  }

  @Test
  @Deployment(resources = ONE_TASK_PROCESS)
  public void shouldReturnHistoricTasksWithNullBusinessStatusWhenFilterIsOmitted() {
    Task taskWithoutStatus = startOneTaskProcess();

    List<HistoricTaskInstance> historicTasks = historyService.createHistoricTaskInstanceQuery()
        .taskId(taskWithoutStatus.getId())
        .list();

    assertThat(historicTasks)
        .extracting(HistoricTaskInstance::getId)
        .containsExactly(taskWithoutStatus.getId());
    assertThat(historyService.createHistoricTaskInstanceQuery()
        .taskId(taskWithoutStatus.getId())
        .singleResult()
        .getBusinessStatus()).isNull();
  }

  @Test
  @Deployment(resources = ONE_TASK_PROCESS)
  public void shouldSortHistoricTasksByBusinessStatus() {
    Task rejectedTask = startOneTaskProcess();
    Task approvedTask = startOneTaskProcess();
    Task igoTask = startOneTaskProcess();
    taskService.setBusinessStatus(rejectedTask.getId(), "Rejected");
    taskService.setBusinessStatus(approvedTask.getId(), "Approved");
    taskService.setBusinessStatus(igoTask.getId(), "IGO");

    List<String> ascendingTaskIds = historyService.createHistoricTaskInstanceQuery()
        .orderByTaskBusinessStatus()
        .asc()
        .list()
        .stream()
        .map(HistoricTaskInstance::getId)
        .toList();

    assertThat(ascendingTaskIds).containsExactly(approvedTask.getId(), igoTask.getId(), rejectedTask.getId());

    List<String> descendingTaskIds = historyService.createHistoricTaskInstanceQuery()
        .orderByTaskBusinessStatus()
        .desc()
        .list()
        .stream()
        .map(HistoricTaskInstance::getId)
        .toList();

    assertThat(descendingTaskIds).containsExactly(rejectedTask.getId(), igoTask.getId(), approvedTask.getId());
  }

  protected Task startOneTaskProcess() {
    ProcessInstance processInstance = runtimeService.startProcessInstanceByKey("oneTaskProcess");
    return taskService.createTaskQuery()
        .processInstanceId(processInstance.getId())
        .singleResult();
  }

  protected void assertBusinessStatusFromBpmn(String namespacePrefix, String namespaceUri,
      String configuredStatus, String expectedStatus) {
    String deploymentId = deployBusinessStatusProcess(namespacePrefix, namespaceUri, configuredStatus);
    try {
      ProcessInstance processInstance = runtimeService.startProcessInstanceByKey("businessStatusProcess");
      Task task = taskService.createTaskQuery()
          .processInstanceId(processInstance.getId())
          .singleResult();

      assertThat(task.getBusinessStatus()).isEqualTo(expectedStatus);
      assertThat(historyService.createHistoricTaskInstanceQuery()
          .taskId(task.getId())
          .singleResult()
          .getBusinessStatus()).isEqualTo(expectedStatus);
    } finally {
      repositoryService.deleteDeployment(deploymentId, true);
    }
  }

  protected String deployBusinessStatusProcess(String namespacePrefix, String namespaceUri, String status) {
    String process = """
        <?xml version="1.0" encoding="UTF-8"?>
        <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
            xmlns:%s="%s" targetNamespace="Examples">
          <process id="businessStatusProcess" isExecutable="true">
            <startEvent id="start" />
            <sequenceFlow id="flow1" sourceRef="start" targetRef="task" />
            <userTask id="task" %s:businessStatus="%s" />
            <sequenceFlow id="flow2" sourceRef="task" targetRef="end" />
            <endEvent id="end" />
          </process>
        </definitions>
        """.formatted(namespacePrefix, namespaceUri, namespacePrefix, status);
    return repositoryService.createDeployment()
        .addString("businessStatusProcess.bpmn", process)
        .deploy()
        .getId();
  }

  protected void assertBusinessStatus(String taskId, String expectedStatus) {
    Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
    assertThat(task.getBusinessStatus()).isEqualTo(expectedStatus);

    HistoricTaskInstance historicTask = historyService.createHistoricTaskInstanceQuery()
        .taskId(taskId)
        .singleResult();
    assertThat(historicTask.getBusinessStatus()).isEqualTo(expectedStatus);
  }

  protected UserOperationLogQuery businessStatusOperations(String taskId) {
    return historyService.createUserOperationLogQuery()
        .taskId(taskId)
        .operationType(OPERATION_TYPE_SET_BUSINESS_STATUS)
        .property(BUSINESS_STATUS)
        .orderByTimestamp()
        .asc();
  }

  protected void assertOperation(UserOperationLogEntry entry, String oldValue, String newValue) {
    assertThat(entry.getProperty()).isEqualTo(BUSINESS_STATUS);
    assertThat(entry.getOrgValue()).isEqualTo(oldValue);
    assertThat(entry.getNewValue()).isEqualTo(newValue);
    assertThat(entry.getCategory()).isEqualTo(UserOperationLogEntry.CATEGORY_TASK_WORKER);
  }
}
