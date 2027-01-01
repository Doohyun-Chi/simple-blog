-- One interval of a worklog, see DBSCHEMA.md "Worklog schema". Run once, before the BE that reads it is deployed. A row is never changed
-- or removed. STALLED rows are made at the completion of the worklog. No foreign key and no CHECK constraint holds any column.
CREATE TABLE IF NOT EXISTS TB_WORKLOG_ENTRY (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  WORKLOG_ID BIGINT UNSIGNED NOT NULL COMMENT 'the worklog the interval belongs to',
  KIND VARCHAR(10) NOT NULL COMMENT 'AGENT, HUMAN or STALLED',
  STAGE VARCHAR(20) NULL COMMENT 'DESIGN, SPEC, BE, FE, REVIEW, FIX, USER_CHECK, RELEASE or RETRO; null for STALLED',
  SUMMARY VARCHAR(1000) NULL COMMENT 'plain text, what was done; null for STALLED',
  STALL_REASON VARCHAR(10) NULL COMMENT 'DECISION, APPROVAL, CHECK or REVIEW; null when unknown or not STALLED',
  ACTOR_ID BIGINT UNSIGNED NULL COMMENT 'the user, or the owner of the MCP key; null for STALLED',
  AGENT_NAME VARCHAR(50) NULL COMMENT 'for AGENT the agent that worked, for HUMAN the agent that recorded it; null for STALLED',
  SESSION_ID VARCHAR(100) NULL COMMENT 'the session of the agent; null unless AGENT. Never sent to a client',
  STARTED_DATETIME DATETIME NOT NULL COMMENT 'KST, whole seconds',
  ENDED_DATETIME DATETIME NOT NULL COMMENT 'KST, whole seconds',
  ACTIVE_SECONDS BIGINT NULL COMMENT 'the time the agent was active; null unless AGENT',
  CREATED_DATETIME DATETIME NOT NULL COMMENT 'KST, whole seconds',
  PRIMARY KEY (ID),
  INDEX IDX_TB_WORKLOG_ENTRY_WORKLOG_STARTED (WORKLOG_ID, STARTED_DATETIME)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
