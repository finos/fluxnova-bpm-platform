--
-- Copyright 2025 FINOS
--
-- The source files in this repository are made available under the Apache License Version 2.0.
--
-- SPDX-License-Identifier: Apache-2.0
--
-- Fluxnova uses and includes third-party dependencies published under various licenses.
-- By downloading and using Fluxnova artifacts, you agree to their terms and conditions.
--

alter table ACT_HI_DETAIL add column if not exists RESTRICTED_ boolean;

create index if not exists ACT_IDX_HI_DETAIL_RESTRICTED on ACT_HI_DETAIL(RESTRICTED_);

insert into ACT_GE_SCHEMA_LOG
values ('1700', CURRENT_TIMESTAMP, '3.2.0');
