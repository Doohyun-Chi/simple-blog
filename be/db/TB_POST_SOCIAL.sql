-- Post social (like) tables, see DBSCHEMA.md. The schema is not managed by Hibernate (ddl-auto=none): run this once.
-- No foreign key holds POST_ID or USER_ID: the application removes the rows of a post that is deleted.

-- One row per user and post. ISSUED_KEY is the key of the request last applied to the row and REQUESTED_DATETIME when
-- that request was made; IS_VALID false is a cancelled like, removed by the hourly cleanup.
CREATE TABLE IF NOT EXISTS TB_POST_SOCIAL (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  POST_ID BIGINT UNSIGNED NOT NULL,
  USER_ID BIGINT UNSIGNED NOT NULL,
  ISSUED_KEY CHAR(36) NOT NULL,
  IS_VALID BOOLEAN NOT NULL DEFAULT TRUE,
  REQUESTED_DATETIME DATETIME(6) NOT NULL COMMENT 'UTC',
  PRIMARY KEY (ID),
  UNIQUE INDEX IDX_TB_POST_SOCIAL_ISSUED_KEY (ISSUED_KEY),
  UNIQUE INDEX IDX_TB_POST_SOCIAL_POST_USER (POST_ID, USER_ID),
  INDEX IDX_TB_POST_SOCIAL_POST_VALID (POST_ID, IS_VALID)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

-- The number of valid likes of a post, one row per post once it is first liked.
CREATE TABLE IF NOT EXISTS TB_POST_SOCIAL_STAT (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  POST_ID BIGINT UNSIGNED NOT NULL,
  SOCIAL_COUNT INT NOT NULL DEFAULT 0,
  PRIMARY KEY (ID),
  UNIQUE INDEX IDX_TB_POST_SOCIAL_STAT_POST (POST_ID)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
