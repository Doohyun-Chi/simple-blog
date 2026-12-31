package com.simpleblog.entity;

import com.fasterxml.jackson.annotation.JsonValue;

/** {@code TB_CIRCLE_AUDIT_LOG.ACTION}: what changed, the codes of architecture-for-circle #112. */
public enum AuditAction {

	CIRCLE_CREATE, CIRCLE_UPDATE, CIRCLE_COEDIT_DEFAULT, MEMBER_INVITE, MEMBER_JOIN, MEMBER_REMOVE, ROLE_CHANGE,
	PERMISSION_CHANGE, POST_LINK, POST_UNLINK, POST_CREATE, POST_UPDATE, POST_PUBLISH, POST_UNPUBLISH, POST_MOVE, POST_COPY, POST_DELETE,
	POST_READ, COEDIT_CHANGE,
	COMMENT_CREATE, COMMENT_REPLY, COMMENT_RESOLVE;

	@JsonValue
	public String code() {
		return name();
	}

	public static AuditAction of(String code) {
		return valueOf(code);
	}

}
