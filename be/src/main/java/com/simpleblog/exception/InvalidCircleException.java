package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** The circle input is unusable. Answered with 400. */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidCircleException extends RuntimeException {

	public InvalidCircleException(String message) {
		super(message);
	}

}
