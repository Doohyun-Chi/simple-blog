-- What a worklog entry rests on, see DBSCHEMA.md "Worklog schema". Run once, before the BE that reads it is deployed. A row is never
-- changed or removed. No foreign key and no CHECK constraint holds any column.
CREATE TABLE IF NOT EXISTS TB_WORKLOG_REF (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  ENTRY_ID BIGINT UNSIGNED NOT NULL COMMENT 'the entry the reference belongs to',
  KIND VARCHAR(10) NOT NULL COMMENT 'COMMIT, PR or DECISION',
  REF_VALUE VARCHAR(500) NULL COMMENT 'the commit hash, or the URL of the pull request; null for DECISION',
  DECISION_ID BIGINT UNSIGNED NULL COMMENT 'the decision; null unless DECISION',
  PRIMARY KEY (ID),
  INDEX IDX_TB_WORKLOG_REF_ENTRY (ENTRY_ID),
  INDEX IDX_TB_WORKLOG_REF_DECISION (DECISION_ID)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
