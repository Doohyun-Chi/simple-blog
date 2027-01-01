-- Integrations connected to posts and templates, see DBSCHEMA.md "Post integration scheme". The schema is not managed by Hibernate
-- (ddl-auto=none): run this once, before the BE that reads it is deployed. One row per integration of a post or template; a row is
-- added when it is connected and removed when it is disconnected or its post is deleted. No foreign key holds POST_ID: the application
-- checks it. No CHECK constraint holds INTEGRATION_TYPE: the values are those of IntegrationType (ARCHITECTURE for now).

CREATE TABLE IF NOT EXISTS TB_POST_INTEGRATION (
  POST_ID BIGINT UNSIGNED NOT NULL,
  INTEGRATION_TYPE VARCHAR(20) NOT NULL,
  CREATED_DATETIME DATETIME(6) NOT NULL COMMENT 'KST; when the integration was connected, kept by a save that keeps it',
  PRIMARY KEY (POST_ID, INTEGRATION_TYPE)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
