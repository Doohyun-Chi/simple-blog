package com.simpleblog.entity;

import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * What a like request asks for: to like a post or to cancel the like. {@link #valid()} is the {@code TB_POST_SOCIAL.IS_VALID}
 * the row has once the request is applied. The code is the form the request takes on the queue.
 */
public enum SocialAction {

	LIKE("like", true), UNLIKE("unlike", false);

	private final String code;

	private final boolean valid;

	SocialAction(String code, boolean valid) {
		this.code = code;
		this.valid = valid;
	}

	@JsonValue
	public String code() {
		return this.code;
	}

	/** Whether the like stands once the request is applied. */
	public boolean valid() {
		return this.valid;
	}

	/** The action with exactly this code; any other value means a message this application does not know. */
	public static SocialAction of(String code) {
		return Arrays.stream(values())
			.filter((action) -> action.code.equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown social action: " + code));
	}

}
