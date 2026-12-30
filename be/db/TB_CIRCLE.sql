-- Circle table, see the architecture of the circle (architecture-for-circle). The schema is not managed by Hibernate (ddl-auto=none): run this once.
-- DESCRIPTION is the column of the design's desc, which is an SQL reserved word. No foreign key; the circle is referenced logically.
CREATE TABLE IF NOT EXISTS TB_CIRCLE (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  SLUG VARCHAR(200) NOT NULL,
  NAME VARCHAR(128) NOT NULL,
  DESCRIPTION VARCHAR(1024) NULL,
  ALLOW_COEDIT TINYINT(1) NOT NULL DEFAULT 0 COMMENT 'default co-editing of the posts listed in the circle',
  CREATED_DATE DATETIME(6) NOT NULL COMMENT 'KST',
  PRIMARY KEY (ID),
  UNIQUE INDEX IDX_TB_CIRCLE_SLUG (SLUG)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
