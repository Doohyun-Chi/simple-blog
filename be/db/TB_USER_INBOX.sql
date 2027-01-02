-- Notifications of the users, see architecture-for-notification (the design of the notification inbox, DBSCHEMA.md). The schema is not
-- managed by Hibernate (ddl-auto=none): run this once by hand. A row is one alert of one user: who it is for (USER_ID), the post it is
-- about (POST_ID, null when the alert is about no post: an invitation, a new member, being added), who made the change (ACTOR_ID and ACTOR_KIND, USER or AGENT; for an agent, the owner of
-- the MCP key), when (CREATED_DATETIME, KST), whether it is shown (PUBLISHED_DATETIME, null while it waits to be merged) and read
-- (READ_DATETIME, null while unread), the fixed TITLE of its sort and a MESSAGE of Markdown made by the server. No foreign key and no
-- check constraint: the application checks the values.
CREATE TABLE IF NOT EXISTS TB_USER_INBOX (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  USER_ID BIGINT UNSIGNED NOT NULL COMMENT 'the user who receives the alert',
  POST_ID BIGINT UNSIGNED NULL COMMENT 'the post the alert is about; null for an invitation, a new member or being added',
  ACTOR_ID BIGINT UNSIGNED NOT NULL COMMENT 'the user who made the change; for an agent, the owner of the MCP key',
  ACTOR_KIND VARCHAR(10) NOT NULL COMMENT 'USER or AGENT',
  CREATED_DATETIME DATETIME(6) NOT NULL COMMENT 'KST; a merged body change alert holds the latest change',
  PUBLISHED_DATETIME DATETIME(6) NULL COMMENT 'KST, when shown to the user; null while it waits to be merged',
  READ_DATETIME DATETIME(6) NULL COMMENT 'KST, when first read; null while unread',
  TITLE VARCHAR(100) NOT NULL COMMENT 'a fixed phrase of the sort of the alert; never a post title',
  MESSAGE TEXT NOT NULL COMMENT 'Markdown made by the server, with relative links only; no content of a comment or a post',
  PRIMARY KEY (ID),
  INDEX IDX_TB_USER_INBOX_USER_CREATED (USER_ID, CREATED_DATETIME),
  INDEX IDX_TB_USER_INBOX_USER_READ (USER_ID, READ_DATETIME),
  INDEX IDX_TB_USER_INBOX_PUBLISHED (PUBLISHED_DATETIME),
  INDEX IDX_TB_USER_INBOX_POST (POST_ID)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
