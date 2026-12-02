-- User personalization table, see DBSCHEMA.md. The schema is not managed by Hibernate (ddl-auto=none): run this once.
-- A user has no row until they save their personalization or renew their MCP access key; the application answers the defaults meanwhile.
CREATE TABLE IF NOT EXISTS TB_USER_SETTING (
  USER_ID BIGINT UNSIGNED NOT NULL,
  NICK VARCHAR(60) NULL,
  MAIN_THEME VARCHAR(256) NOT NULL,
  SUB_THEME VARCHAR(256) NOT NULL,
  ABOUT_NAME VARCHAR(100) NOT NULL,
  ABOUT_SLUG VARCHAR(200) NOT NULL,
  WORKING_NAME VARCHAR(100) NOT NULL,
  WORKING_SLUG VARCHAR(200) NOT NULL,
  IDLE_INTERVAL INT UNSIGNED NOT NULL DEFAULT 5 COMMENT 'minutes without typing before the editor is idle; 1 to 60, checked by the application',
  MCP_ACCESS_KEY VARCHAR(255) NULL,
  MODIFIED_DATE DATETIME(6) NOT NULL,
  PRIMARY KEY (USER_ID),
  UNIQUE INDEX IDX_TB_USER_SETTING_MCP_ACCESS_KEY (MCP_ACCESS_KEY)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

-- A table created before the MCP access key was looked up gets its index with:
-- ALTER TABLE TB_USER_SETTING ADD UNIQUE INDEX IDX_TB_USER_SETTING_MCP_ACCESS_KEY (MCP_ACCESS_KEY);

-- A table created before the idle interval was kept gets its column with (existing rows start at 5 minutes):
-- ALTER TABLE TB_USER_SETTING ADD COLUMN IDLE_INTERVAL INT UNSIGNED NOT NULL DEFAULT 5
--   COMMENT 'minutes without typing before the editor is idle; 1 to 60, checked by the application' AFTER WORKING_SLUG;
