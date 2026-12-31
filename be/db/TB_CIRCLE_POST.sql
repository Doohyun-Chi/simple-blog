-- Posts listed in a circle, see the architecture of the circle. The schema is not managed by Hibernate (ddl-auto=none): run this once.
-- A post is listed in a circle by a row here; a post belongs to one circle from its creation (posts listed in several before keep their
-- rows). ALLOW_COEDIT is copied from the circle's default when the post is listed. LISTED_DATETIME also decides which comments show:
-- only those made after it. A move that leaves the comments behind sets it to the move; one that takes them keeps it. No foreign key holds POST_ID
-- or CIRCLE_ID: the application checks them.
CREATE TABLE IF NOT EXISTS TB_CIRCLE_POST (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  POST_ID BIGINT UNSIGNED NOT NULL,
  CIRCLE_ID BIGINT UNSIGNED NOT NULL,
  LISTED_DATETIME DATETIME(6) NOT NULL COMMENT 'KST; only comments made after it are shown',
  ALLOW_COEDIT TINYINT(1) NOT NULL DEFAULT 0 COMMENT 'co-editing of this post, copied from the circle when listed',
  PRIMARY KEY (ID),
  UNIQUE INDEX IDX_TB_CIRCLE_POST_CIRCLE_POST (CIRCLE_ID, POST_ID),
  INDEX IDX_TB_CIRCLE_POST_CIRCLE_LISTED (CIRCLE_ID, LISTED_DATETIME),
  INDEX IDX_TB_CIRCLE_POST_POST (POST_ID)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
