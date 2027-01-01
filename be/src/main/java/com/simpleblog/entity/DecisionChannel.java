package com.simpleblog.entity;

import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * {@code TB_DECISION_EVENT.CHANNEL}: how a change was made. WEB is a person on the screen; CONSOLE is a person's answer in the
 * agent's console, recorded by the agent; MCP is an agent's own record. Only a person approves or revokes, so those are WEB or CONSOLE.
 */
public enum DecisionChannel {

	WEB, CONSOLE, MCP;

	@JsonValue
	public String code() {
		return name();
	}

	public static DecisionChannel of(String code) {
		return Arrays.stream(values())
			.filter((channel) -> channel.name().equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown decision channel: " + code));
	}

}
