package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** No comment with this id is on the post. Answered with 404. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class CommentNotFoundException extends RuntimeException {

	public CommentNotFoundException(long commentId) {
		super("No comment " + commentId + " on this post.");
	}

	public CommentNotFoundException(String anchorKey) {
		super("No comment has the link key " + anchorKey + ".");
	}

}
