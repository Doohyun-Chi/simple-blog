-- Inline comments on a circle post, see the architecture of the circle (#83~#89). The schema is not managed by Hibernate
-- (ddl-auto=none): run this once. A root comment is made on a text of the body and carries its anchor (ANCHOR_KEY, the
-- {anchor-key} of its comment link, null once the comment is a comment on the whole post); a reply has PARENT_ID set to its
-- root and no anchor. AUTHOR_KIND is USER or AGENT (an agent acting with the MCP key of a user; AUTHOR_ID is that user).
-- No foreign key holds POST_ID, PARENT_ID or AUTHOR_ID: the application checks them.
CREATE TABLE IF NOT EXISTS TB_POST_INLINE_COMMENT (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  POST_ID BIGINT UNSIGNED NOT NULL,
  PARENT_ID BIGINT UNSIGNED NULL COMMENT 'the root comment of a reply; null for a root comment',
  ANCHOR_KEY VARCHAR(64) NULL COMMENT 'the anchor-key of the comment link; null for a reply and for a comment on the whole post',
  ANCHOR_TEXT VARCHAR(1000) NULL COMMENT 'the text the root comment was made on, as it was then; null for a reply',
  AUTHOR_KIND VARCHAR(10) NOT NULL COMMENT 'USER or AGENT',
  AUTHOR_ID BIGINT UNSIGNED NOT NULL COMMENT 'the user who wrote it, or the owner of the MCP key of an agent',
  COMMENT TEXT NOT NULL COMMENT 'Markdown, at most 4000 characters',
  RESOLVED TINYINT(1) NOT NULL DEFAULT 0 COMMENT 'the state of the thread; set on the root comment only',
  CREATED_DATETIME DATETIME(6) NOT NULL COMMENT 'KST',
  PRIMARY KEY (ID),
  UNIQUE INDEX IDX_TB_POST_INLINE_COMMENT_ANCHOR (POST_ID, ANCHOR_KEY),
  INDEX IDX_TB_POST_INLINE_COMMENT_POST (POST_ID, CREATED_DATETIME),
  INDEX IDX_TB_POST_INLINE_COMMENT_PARENT (PARENT_ID)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
