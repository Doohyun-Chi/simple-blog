package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** The invitation has expired or was already used. Answered with 410. */
@ResponseStatus(HttpStatus.GONE)
public class CircleGoneException extends RuntimeException {

	public CircleGoneException(String message) {
		super(message);
	}

}
