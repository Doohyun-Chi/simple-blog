-- Post template table, see DBSCHEMA.md. The schema is not managed by Hibernate (ddl-auto=none): run this once.
-- One row per template, a row of TB_POST whose TYPE is template. SLUG, STATUS, AUTHOR_ID and MODIFIED_DATETIME are kept
-- equal to that row's in the same transaction, so the template list never reads TB_POST and its content.
-- No foreign key holds POST_ID: the application removes the row with its post.

CREATE TABLE IF NOT EXISTS TB_POST_TEMPLATE (
  POST_ID BIGINT UNSIGNED NOT NULL,
  SLUG VARCHAR(200) NOT NULL,
  STATUS VARCHAR(20) NOT NULL,
  AUTHOR_ID BIGINT UNSIGNED NOT NULL,
  TEMPLATE_NAME VARCHAR(130) NOT NULL,
  PURPOSE VARCHAR(500) NULL,
  MODIFIED_DATETIME DATETIME(6) NOT NULL COMMENT 'KST',
  PRIMARY KEY (POST_ID),
  UNIQUE INDEX UK_TB_POST_TEMPLATE_SLUG (SLUG),
  INDEX IDX_TB_POST_TEMPLATE_AUTHOR (AUTHOR_ID, MODIFIED_DATETIME DESC),
  INDEX IDX_TB_POST_TEMPLATE_STATUS (STATUS, MODIFIED_DATETIME DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
