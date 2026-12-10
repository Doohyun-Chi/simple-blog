-- Hashtag tables, see DBSCHEMA.md. The schema is not managed by Hibernate (ddl-auto=none): run this once.
-- No foreign key holds TAG_ID or POST_ID: the application removes the rows of a post that is deleted.
-- The collation is utf8mb4_bin, so the TAG_KEY unique index tells the case apart: TAG_KEY is the lower case of TAG_WORD, written
-- by the application, and that is what makes a tag the same word in any case.

-- A hash tag. TAG_WORD is the spelling saved first, kept for display; TAG_KEY is its lower case, what lookups and the unique index
-- use. REF_COUNT is the number of rows of TB_HASHTAG_REF of the tag, kept by the application and never below 0; a row stays when it
-- reaches 0. The REF_COUNT index serves the tag cloud (GET /public/api/v1/hashtags), which reads the most used tags.
-- TAG_WORD and TAG_KEY are as long as TB_POST.HASH_TAGS, so every tag fits.
CREATE TABLE IF NOT EXISTS TB_HASHTAG (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  TAG_WORD VARCHAR(200) NOT NULL,
  TAG_KEY VARCHAR(200) NOT NULL,
  REF_COUNT INT NOT NULL DEFAULT 0,
  CREATED_DATETIME DATETIME(6) NOT NULL COMMENT 'KST',
  PRIMARY KEY (ID),
  UNIQUE INDEX IDX_TB_HASHTAG_TAG_KEY (TAG_KEY),
  INDEX IDX_TB_HASHTAG_REF_COUNT (REF_COUNT)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;

-- A post that carries a tag, one row per tag and post. The primary key also serves the posts of a tag; the POST_ID index finds
-- the tags of a post that is deleted.
CREATE TABLE IF NOT EXISTS TB_HASHTAG_REF (
  TAG_ID BIGINT UNSIGNED NOT NULL,
  POST_ID BIGINT UNSIGNED NOT NULL,
  PRIMARY KEY (TAG_ID, POST_ID),
  INDEX IDX_TB_HASHTAG_REF_POST (POST_ID)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
