-- The questions of an architecture document, see DBSCHEMA.md "Architecture decision schema". The schema is not managed by Hibernate
-- (ddl-auto=none): run this once, before the BE that reads it is deployed. One row per question; it starts the thread of its decisions.
-- SYNCED_* is the place where the final decision was written into the document; null until it is. No foreign key and no CHECK
-- constraint holds any column: the application checks them.
CREATE TABLE IF NOT EXISTS TB_DECISION_ISSUE (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  POST_ID BIGINT UNSIGNED NOT NULL COMMENT 'the architecture document the question was raised on',
  ISSUE_NUMBER INT UNSIGNED NOT NULL COMMENT 'the number of the issue in its post, from 1; never changes, never reused',
  POST_TITLE VARCHAR(130) NOT NULL COMMENT 'the title of the post when the issue was raised',
  QUESTION VARCHAR(1000) NOT NULL COMMENT 'plain text, what has to be decided',
  AUTHOR_KIND VARCHAR(10) NOT NULL COMMENT 'USER or AGENT',
  AUTHOR_ID BIGINT UNSIGNED NOT NULL COMMENT 'the user, or the owner of the MCP key',
  AGENT_NAME VARCHAR(50) NULL COMMENT 'the agent that raised it; null for a person',
  CREATED_DATETIME DATETIME(6) NOT NULL COMMENT 'KST',
  SYNCED_DECISION_ID BIGINT UNSIGNED NULL COMMENT 'the decision written into the document; null before that',
  SYNCED_ANCHOR VARCHAR(255) NULL COMMENT 'the heading line of the section it was written into',
  SYNCED_VERSION BIGINT UNSIGNED NULL COMMENT 'the version of the post that holds it',
  SYNCED_DATETIME DATETIME(6) NULL COMMENT 'KST; null means not written into the document',
  PRIMARY KEY (ID),
  UNIQUE INDEX IDX_TB_DECISION_ISSUE_POST_NUMBER (POST_ID, ISSUE_NUMBER)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
