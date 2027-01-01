package com.simpleblog.entity;

/**
 * Who made a change of the decisions and through which channel. A person on the screen is a USER on WEB; a person's answer in the
 * console is a USER on CONSOLE, with the agent that recorded it in {@code agentName} and the key's user in {@code userId}; an agent's
 * own record is an AGENT on MCP.
 */
public record DecisionActor(AuthorKind kind, long userId, String agentName, DecisionChannel channel) {

	/** A person on the screen. */
	public static DecisionActor person(long userId) {
		return new DecisionActor(AuthorKind.USER, userId, null, DecisionChannel.WEB);
	}

	/** A person's answer recorded by the agent {@code agentName} with the key of the person. */
	public static DecisionActor console(long userId, String agentName) {
		return new DecisionActor(AuthorKind.USER, userId, agentName, DecisionChannel.CONSOLE);
	}

	/** An agent acting with the key of {@code userId}. */
	public static DecisionActor agent(long userId, String agentName) {
		return new DecisionActor(AuthorKind.AGENT, userId, agentName, DecisionChannel.MCP);
	}

	/** The agent name of a row this actor writes: only an agent's row has one; a person's row has none. */
	public String rowAgentName() {
		return this.kind == AuthorKind.AGENT ? this.agentName : null;
	}

}
