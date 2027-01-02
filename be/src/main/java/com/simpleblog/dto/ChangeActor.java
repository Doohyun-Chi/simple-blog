package com.simpleblog.dto;

import com.simpleblog.component.McpAuthentication;
import com.simpleblog.entity.AuthorKind;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Who made a change, taken when the change is published: the async processing of a notification has no session. {@code userId} is
 * the user who acted, for an agent the owner of the MCP key; {@code kind} tells a person from an agent.
 */
public record ChangeActor(long userId, AuthorKind kind) {

	/** The actor of the current request: an agent when the request came through an MCP key, otherwise a person. */
	public static ChangeActor current(long userId) {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		return new ChangeActor(userId, authentication instanceof McpAuthentication ? AuthorKind.AGENT : AuthorKind.USER);
	}

	/** Whether this actor is the user {@code recipientId} as a person. An agent's change is told to its owner too. */
	public boolean isPersonOf(long recipientId) {
		return this.kind == AuthorKind.USER && this.userId == recipientId;
	}

}
