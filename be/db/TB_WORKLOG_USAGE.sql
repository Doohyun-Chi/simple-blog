-- The calls and tokens of an AGENT entry, one row per model, see DBSCHEMA.md "Worklog schema". Run once, before the BE that reads it is
-- deployed. A row is never changed or removed. No foreign key and no CHECK constraint holds any column.
CREATE TABLE IF NOT EXISTS TB_WORKLOG_USAGE (
  ENTRY_ID BIGINT UNSIGNED NOT NULL COMMENT 'the AGENT entry',
  MODEL VARCHAR(100) NOT NULL COMMENT 'the model, or the agent name when the model is not known',
  CALL_COUNT BIGINT NOT NULL,
  OUTPUT_TOKENS BIGINT NOT NULL,
  CACHE_READ_TOKENS BIGINT NOT NULL,
  CACHE_WRITE_TOKENS BIGINT NOT NULL,
  UNCACHED_INPUT_TOKENS BIGINT NOT NULL,
  PRIMARY KEY (ENTRY_ID, MODEL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
