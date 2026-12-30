package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** The requester is a member but lacks the role or the permission the action needs. Answered with 403. */
@ResponseStatus(HttpStatus.FORBIDDEN)
public class CircleForbiddenException extends RuntimeException {

	public CircleForbiddenException(String message) {
		super(message);
	}

}
