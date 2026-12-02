package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** The limit of the highlights is outside 1 to 12. Answered with 400. */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidHighlightLimitException extends RuntimeException {

	public InvalidHighlightLimitException(String message) {
		super(message);
	}

}
