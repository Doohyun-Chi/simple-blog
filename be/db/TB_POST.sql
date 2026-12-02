-- Post table, see DBSCHEMA.md. The schema is not managed by Hibernate (ddl-auto=none): run this once.
-- STATUS is draft, publish or private and TYPE is post, page or template (PostStatus, PostType); no CHECK constraint holds them.

CREATE TABLE IF NOT EXISTS TB_POST (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  SLUG VARCHAR(200) NOT NULL,
  TITLE VARCHAR(200) NOT NULL,
  STATUS VARCHAR(20) NOT NULL,
  TYPE VARCHAR(20) NOT NULL,
  CONTENT LONGTEXT NOT NULL,
  AUTHOR_ID BIGINT UNSIGNED NOT NULL,
  AUTHOR_NICK VARCHAR(60) NULL,
  HASH_TAGS VARCHAR(200) NULL,
  SNS_LINK VARCHAR(2048) NULL,
  CREATED_DATETIME DATETIME(6) NOT NULL COMMENT 'UTC',
  PUBLISHED_DATETIME DATETIME(6) NULL COMMENT 'UTC; first published, kept when back to draft',
  MODIFIED_DATETIME DATETIME(6) NOT NULL COMMENT 'UTC',
  VERSION BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'saves so far; the optimistic lock',
  MODIFIED_SOURCE VARCHAR(20) NULL COMMENT 'editor or mcp; null before it was recorded',
  PRIMARY KEY (ID),
  UNIQUE INDEX IDX_TB_POST_SLUG (SLUG),
  INDEX IDX_TB_POST_CREATED_DATETIME (CREATED_DATETIME DESC),
  INDEX IDX_TB_POST_PUBLISHED_DATETIME (PUBLISHED_DATETIME DESC),
  INDEX IDX_TB_POST_TYPE (TYPE),
  INDEX IDX_TB_POST_STATUS (STATUS)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

-- A table created before the author's nick name was kept gets its column with:
-- ALTER TABLE TB_POST ADD COLUMN AUTHOR_NICK VARCHAR(60) NULL AFTER AUTHOR_ID;

-- A table created before the publish time was kept gets its column and index, and its published rows count as published
-- when they were created:
-- ALTER TABLE TB_POST ADD COLUMN PUBLISHED_DATETIME DATETIME(6) NULL COMMENT 'UTC; first published, kept when back to draft'
--   AFTER CREATED_DATETIME, ADD INDEX IDX_TB_POST_PUBLISHED_DATETIME (PUBLISHED_DATETIME DESC);
-- UPDATE TB_POST SET PUBLISHED_DATETIME = CREATED_DATETIME WHERE STATUS = 'publish';

-- A table created before edit conflicts were detected gets its columns with (existing rows start at VERSION 0, no source):
-- ALTER TABLE TB_POST ADD COLUMN VERSION BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'saves so far; the optimistic lock',
--   ADD COLUMN MODIFIED_SOURCE VARCHAR(20) NULL COMMENT 'editor or mcp; null before it was recorded';
