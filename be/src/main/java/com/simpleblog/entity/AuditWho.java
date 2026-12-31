package com.simpleblog.entity;

/**
 * Who made a change and how: the user, the kind (USER for the web, AGENT for an MCP key), the channel and, for MCP, the last six
 * characters of the key.
 */
public record AuditWho(long userId, AuthorKind kind, AuditChannel channel, String keyTail) {

	public static AuditWho web(long userId) {
		return new AuditWho(userId, AuthorKind.USER, AuditChannel.WEB, null);
	}

	public static AuditWho mcp(long userId, String keyTail) {
		return new AuditWho(userId, AuthorKind.AGENT, AuditChannel.MCP, keyTail);
	}

}
