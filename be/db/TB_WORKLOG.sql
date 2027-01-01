-- The work done on an architecture document, see DBSCHEMA.md "Worklog schema". The schema is not managed by Hibernate (ddl-auto=none):
-- run this once, before the BE that reads it is deployed. One row per piece of work, from its opening until a person completes it; a
-- post has at most one OPEN worklog. No foreign key and no CHECK constraint holds any column: the application checks them.
CREATE TABLE IF NOT EXISTS TB_WORKLOG (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  POST_ID BIGINT UNSIGNED NOT NULL COMMENT 'the architecture document',
  POST_TITLE VARCHAR(130) NOT NULL COMMENT 'the title of the post when the worklog was opened',
  TITLE VARCHAR(200) NOT NULL COMMENT 'the name of the work',
  STATUS VARCHAR(10) NOT NULL COMMENT 'OPEN or COMPLETED',
  CREATED_DATETIME DATETIME NOT NULL COMMENT 'KST, whole seconds',
  COMPLETED_USER_ID BIGINT UNSIGNED NULL COMMENT 'the user who decided the completion; null before it',
  COMPLETED_CHANNEL VARCHAR(10) NULL COMMENT 'WEB or CONSOLE; null before the completion',
  COMPLETED_DATETIME DATETIME NULL COMMENT 'KST, whole seconds; null before the completion',
  TOTAL_SECONDS BIGINT NULL COMMENT 'from the first start to the last end of the work; set at the completion',
  WORKED_SECONDS BIGINT NULL COMMENT 'the union of the AGENT and HUMAN intervals; set at the completion',
  PRIMARY KEY (ID),
  INDEX IDX_TB_WORKLOG_POST_STATUS (POST_ID, STATUS)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
