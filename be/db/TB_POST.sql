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
  CREATED_DATETIME DATETIME(6) NOT NULL COMMENT 'KST',
  PUBLISHED_DATETIME DATETIME(6) NULL COMMENT 'KST; first published, kept when back to draft',
  MODIFIED_DATETIME DATETIME(6) NOT NULL COMMENT 'KST',
  VERSION BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'saves so far; the optimistic lock',
  MODIFIED_SOURCE VARCHAR(20) NULL COMMENT 'editor or mcp; null before it was recorded',
  MODIFIED_USER_ID BIGINT UNSIGNED NULL COMMENT 'user who made the last save (the key owner for mcp); logical reference to TB_USER, null before it was recorded',
  THUMBNAIL_URL VARCHAR(2048) NULL COMMENT 'source of the first image as written in the content; null until processed',
  POST_SUMMARY VARCHAR(255) NULL COMMENT 'first 200 characters of the content as plain text; null until processed',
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
-- ALTER TABLE TB_POST ADD COLUMN PUBLISHED_DATETIME DATETIME(6) NULL COMMENT 'KST; first published, kept when back to draft'
--   AFTER CREATED_DATETIME, ADD INDEX IDX_TB_POST_PUBLISHED_DATETIME (PUBLISHED_DATETIME DESC);
-- UPDATE TB_POST SET PUBLISHED_DATETIME = CREATED_DATETIME WHERE STATUS = 'publish';

-- A table created before edit conflicts were detected gets its columns with (existing rows start at VERSION 0, no source):
-- ALTER TABLE TB_POST ADD COLUMN VERSION BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'saves so far; the optimistic lock',
--   ADD COLUMN MODIFIED_SOURCE VARCHAR(20) NULL COMMENT 'editor or mcp; null before it was recorded';

-- A table created before the last saver was kept gets its column with (existing rows stay null):
-- ALTER TABLE TB_POST ADD COLUMN MODIFIED_USER_ID BIGINT UNSIGNED NULL COMMENT 'user who made the last save (the key owner for mcp); logical reference to TB_USER, null before it was recorded';

-- A table created before the post processing gets its columns with (existing rows stay null until ENFORCE_POST_MIGRATION=true
-- fills them on the next start; see README.md):
-- ALTER TABLE TB_POST ADD COLUMN THUMBNAIL_URL VARCHAR(2048) NULL COMMENT 'source of the first image as written in the content; null until processed',
--   ADD COLUMN POST_SUMMARY VARCHAR(255) NULL COMMENT 'first 200 characters of the content as plain text; null until processed';
