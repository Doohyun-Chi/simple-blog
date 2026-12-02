package com.simpleblog.exception;

import com.simpleblog.dto.PostConflict;

/** The version a save carried is not the post's current one, so nothing was saved. Answered with 409 and the latest post. */
public class PostConflictException extends RuntimeException {

	private final PostConflict latest;

	public PostConflictException(PostConflict latest) {
		super("The post was saved since it was read. Read it again and edit its latest content, version " + latest.version() + ".");
		this.latest = latest;
	}

	public PostConflict latest() {
		return this.latest;
	}

}
