package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** The change clashes with the circle's state: a slug in use, a member already in, or the last Captain. Answered with 409. */
@ResponseStatus(HttpStatus.CONFLICT)
public class CircleConflictException extends RuntimeException {

	public CircleConflictException(String message) {
		super(message);
	}

}
