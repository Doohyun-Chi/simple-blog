package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** No circle has this slug, or the requester is not a member of it, or the user is not a member. Answered with 404. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class CircleNotFoundException extends RuntimeException {

	public CircleNotFoundException(String message) {
		super(message);
	}

}
