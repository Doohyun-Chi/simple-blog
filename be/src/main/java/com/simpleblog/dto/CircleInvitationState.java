package com.simpleblog.dto;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * What the requester of an invitation may do with it: {@code open} to join with this account or none, {@code wrongAccount} when the
 * signed-in account is not the invited address, {@code member} when the requester is already a member of the circle.
 */
public enum CircleInvitationState {

	OPEN("open"),
	WRONG_ACCOUNT("wrongAccount"),
	MEMBER("member");

	private final String code;

	CircleInvitationState(String code) {
		this.code = code;
	}

	@JsonValue
	public String code() {
		return this.code;
	}

}
