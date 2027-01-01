package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** A worklog request is malformed or breaks a rule, such as an entry that overlaps an entry of its session. Answered with 400. */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidWorklogException extends RuntimeException {

	public InvalidWorklogException(String message) {
		super(message);
	}

}
