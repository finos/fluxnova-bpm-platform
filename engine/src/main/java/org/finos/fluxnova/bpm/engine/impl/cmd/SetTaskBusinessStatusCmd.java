/*
 * Copyright 2025 FINOS
 *
 * The source files in this repository are made available under the Apache License Version 2.0.
 *
 * SPDX-License-Identifier: Apache-2.0
 *
 * Fluxnova uses and includes third-party dependencies published under various licenses.
 * By downloading and using Fluxnova artifacts, you agree to their terms and conditions.
 */

package org.finos.fluxnova.bpm.engine.impl.cmd;

import org.finos.fluxnova.bpm.engine.history.UserOperationLogEntry;
import org.finos.fluxnova.bpm.engine.impl.persistence.entity.TaskEntity;

/**
 * Command that sets, updates, or removes a task's business status.
 */
public class SetTaskBusinessStatusCmd extends AbstractSetTaskPropertyCmd<String> {

  public SetTaskBusinessStatusCmd(String taskId, String businessStatus) {
    super(taskId, businessStatus, true);
  }

  @Override
  protected String getUserOperationLogName() {
    return UserOperationLogEntry.OPERATION_TYPE_SET_BUSINESS_STATUS;
  }

  @Override
  protected void executeSetOperation(TaskEntity task, String businessStatus) {
    task.setBusinessStatus(businessStatus);
  }
}
