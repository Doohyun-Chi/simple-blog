-- The history of issues and decisions, see DBSCHEMA.md "Architecture decision schema". The schema is not managed by Hibernate
-- (ddl-auto=none): run this once, before the BE that reads it is deployed. A row is never changed or removed. ID is the cursor of a
-- reader following a post: the events of one post are committed in ID order. CHANNEL is WEB, CONSOLE or MCP; APPROVE and REVOKE are
-- WEB or CONSOLE only. No foreign key and no CHECK constraint holds any column: the application checks them.
CREATE TABLE IF NOT EXISTS TB_DECISION_EVENT (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  ISSUE_ID BIGINT UNSIGNED NOT NULL COMMENT 'the question the event belongs to',
  DECISION_ID BIGINT UNSIGNED NULL COMMENT 'the decision or opinion handled; null for the raising of the issue',
  ACTION VARCHAR(10) NOT NULL COMMENT 'CREATE, APPROVE, REVOKE, APPLY or SYNC',
  STATUS VARCHAR(10) NULL COMMENT 'the status of the decision right after this event; null for the raising of an issue',
  CHANNEL VARCHAR(10) NOT NULL COMMENT 'WEB, CONSOLE or MCP',
  ACTOR_KIND VARCHAR(10) NOT NULL COMMENT 'USER or AGENT; USER for CONSOLE',
  ACTOR_ID BIGINT UNSIGNED NOT NULL COMMENT 'the user, or the owner of the MCP key',
  AGENT_NAME VARCHAR(50) NULL COMMENT 'the agent; for CONSOLE the one that recorded the answer; null for WEB',
  CREATED_DATETIME DATETIME(6) NOT NULL COMMENT 'KST',
  PRIMARY KEY (ID),
  INDEX IDX_TB_DECISION_EVENT_ISSUE (ISSUE_ID)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
