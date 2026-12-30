-- Per-post co-editing grants of a circle member. The schema is not managed by Hibernate (ddl-auto=none): run this once.
-- The rows of a member are deleted when the member leaves or is removed; the posts and their history stay.
-- No foreign key holds POST_ID, CIRCLE_ID or USER_ID: the application checks them.
CREATE TABLE IF NOT EXISTS TB_POST_ACL (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  POST_ID BIGINT UNSIGNED NOT NULL,
  CIRCLE_ID BIGINT UNSIGNED NOT NULL,
  USER_ID BIGINT UNSIGNED NOT NULL,
  PERMISSIONS VARCHAR(255) NOT NULL DEFAULT '',
  PRIMARY KEY (ID),
  UNIQUE INDEX IDX_TB_POST_ACL_POST_CIRCLE_USER (POST_ID, CIRCLE_ID, USER_ID),
  INDEX IDX_TB_POST_ACL_CIRCLE_USER (CIRCLE_ID, USER_ID)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
