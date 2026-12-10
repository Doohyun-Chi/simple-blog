package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** The limit of the hash tags is outside 1 to 200. Answered with 400. */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidHashtagLimitException extends RuntimeException {

	public InvalidHashtagLimitException(String message) {
		super(message);
	}

}
