-- Audit log of the circles, see the architecture of the circle (architecture-for-circle, #111~#115). The schema is not managed by
-- Hibernate (ddl-auto=none): run this once. A row says who (ACTOR_ID, and KEY_TAIL, the last six characters of the MCP key when the
-- row came through MCP), what (ACTION, one of the codes of #112 and #117), how (CHANNEL, WEB or MCP) and when (CREATED_DATETIME, KST), and the
-- target: CIRCLE_ID, POST_ID and TARGET_ID, each null when it does not apply. A change is written in the transaction of the change.
-- No foreign key and no check constraint: the application checks the values.
CREATE TABLE IF NOT EXISTS TB_CIRCLE_AUDIT_LOG (
  ID BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  CIRCLE_ID BIGINT UNSIGNED NULL COMMENT 'the circle; null for a private post not linked to a circle',
  POST_ID BIGINT UNSIGNED NULL COMMENT 'the post, when the action is about one',
  ACTOR_ID BIGINT UNSIGNED NOT NULL COMMENT 'the user who acted; for an agent, the owner of the MCP key',
  ACTOR_KIND VARCHAR(10) NOT NULL COMMENT 'USER or AGENT (an agent acting with the MCP key of a user)',
  KEY_TAIL VARCHAR(6) NULL COMMENT 'the last six characters of the MCP key; null when not through MCP',
  CHANNEL VARCHAR(10) NOT NULL COMMENT 'WEB or MCP',
  ACTION VARCHAR(40) NOT NULL COMMENT 'the action code, such as POST_UPDATE or COMMENT_REPLY',
  TARGET_ID BIGINT UNSIGNED NULL COMMENT 'the id of the target when it is not the circle or the post, such as a member or a comment',
  DETAIL TEXT NULL COMMENT 'a short text of the change',
  CREATED_DATETIME DATETIME(6) NOT NULL COMMENT 'KST',
  PRIMARY KEY (ID),
  INDEX IDX_TB_CIRCLE_AUDIT_LOG_CIRCLE (CIRCLE_ID, CREATED_DATETIME),
  INDEX IDX_TB_CIRCLE_AUDIT_LOG_POST (POST_ID, CREATED_DATETIME)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
