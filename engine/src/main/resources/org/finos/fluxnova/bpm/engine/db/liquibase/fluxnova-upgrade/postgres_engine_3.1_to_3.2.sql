--
-- Copyright 2025 FINOS
--
-- The source files in this repository are made available under the Apache License Version 2.0.
--
-- SPDX-License-Identifier: Apache-2.0
--

alter table ACT_RU_TASK add column if not exists BUSINESS_STATUS_ varchar(255);

alter table ACT_HI_TASKINST add column if not exists BUSINESS_STATUS_ varchar(255);

insert into ACT_GE_SCHEMA_LOG
values ('1700', CURRENT_TIMESTAMP, '3.2.0');
