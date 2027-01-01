-- The decisions and opinions of an issue, see DBSCHEMA.md "Architecture decision schema". The schema is not managed by Hibernate
-- (ddl-auto=none): run this once, before the BE that reads it is deployed. A row is never edited except its STATUS; a decision is
-- changed by a new row. An OPINION stays one. No foreign key and no CHECK constraint holds any column: the application checks them.
CREATE TABLE IF NOT EXISTS TB_DECISION (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  ISSUE_ID BIGINT UNSIGNED NOT NULL COMMENT 'the question the decision belongs to',
  CONTENT TEXT NOT NULL COMMENT 'plain text, the decision or the opinion, at most 4000 characters',
  RATIONALE TEXT NULL COMMENT 'plain text, why; required of an agent decision',
  CONTEXT_ANCHOR VARCHAR(255) NULL COMMENT 'the heading line of the section decided from; required of an agent decision',
  CONTEXT_VERSION BIGINT UNSIGNED NULL COMMENT 'the version of the post read for it; null when CONTEXT_ANCHOR is null',
  STATUS VARCHAR(10) NOT NULL COMMENT 'PENDING, DECIDED, APPLIED, REVOKED or OPINION',
  AUTHOR_KIND VARCHAR(10) NOT NULL COMMENT 'USER or AGENT',
  AUTHOR_ID BIGINT UNSIGNED NOT NULL COMMENT 'the user, or the owner of the MCP key',
  AGENT_NAME VARCHAR(50) NULL COMMENT 'the agent that wrote it; null for a person',
  CREATED_DATETIME DATETIME(6) NOT NULL COMMENT 'KST',
  PRIMARY KEY (ID),
  INDEX IDX_TB_DECISION_ISSUE (ISSUE_ID)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
