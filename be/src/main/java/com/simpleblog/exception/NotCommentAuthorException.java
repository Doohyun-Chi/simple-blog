package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Only the author of the post and the author of the root comment may resolve a thread. Answered with 403. */
@ResponseStatus(HttpStatus.FORBIDDEN)
public class NotCommentAuthorException extends RuntimeException {

	public NotCommentAuthorException(long commentId) {
		super("Only the author of the post or of comment " + commentId + " may resolve its thread.");
	}

}
