/*
 * Copyright 2025 FINOS
 *
 * The source files in this repository are made available under the Apache License 2.0.
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package org.finos.fluxnova.bpm.engine.rest.dto.task;

public class BusinessStatusDto {

  private String businessStatus;

  public String getBusinessStatus() {
    return businessStatus;
  }

  public void setBusinessStatus(String businessStatus) {
    this.businessStatus = businessStatus;
  }
}
