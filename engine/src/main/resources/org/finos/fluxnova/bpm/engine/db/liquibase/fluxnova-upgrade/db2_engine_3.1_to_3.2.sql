--
-- Copyright 2025 FINOS
--
-- The source files in this repository are made available under the Apache License Version 2.0.
--
-- SPDX-License-Identifier: Apache-2.0
--

create index ACT_IDX_TASK_PARENT_TASK_ID on ACT_RU_TASK(PARENT_TASK_ID_);
create index ACT_IDX_HI_TASK_INST_PARENT on ACT_HI_TASKINST(PARENT_TASK_ID_);

insert into ACT_GE_SCHEMA_LOG
values ('1700', CURRENT_TIMESTAMP, '3.2.0');
