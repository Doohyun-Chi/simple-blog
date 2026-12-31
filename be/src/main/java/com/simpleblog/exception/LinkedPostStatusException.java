package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * A status that does not fit the post's place (architecture-for-circle #140): publish for a circle post, private for a post in no
 * circle, or a move the place does not allow. Answered with 409, and nothing is saved.
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class LinkedPostStatusException extends RuntimeException {

	public LinkedPostStatusException(long postId) {
		this("The post " + postId + " cannot take this status in its place");
	}

	public LinkedPostStatusException(String message) {
		super(message);
	}

}
