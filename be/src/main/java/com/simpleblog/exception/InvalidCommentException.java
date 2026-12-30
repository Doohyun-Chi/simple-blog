package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** A comment request that is not valid: a required field is missing or too long, or the comment is a reply. Answered with 400. */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidCommentException extends RuntimeException {

	public InvalidCommentException(String message) {
		super(message);
	}

}
