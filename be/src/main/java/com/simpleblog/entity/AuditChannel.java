package com.simpleblog.entity;

import com.fasterxml.jackson.annotation.JsonValue;

/** {@code TB_CIRCLE_AUDIT_LOG.CHANNEL}: how a change was made, on the web or through the MCP server. */
public enum AuditChannel {

	WEB, MCP;

	@JsonValue
	public String code() {
		return name();
	}

	public static AuditChannel of(String code) {
		return valueOf(code);
	}

}
