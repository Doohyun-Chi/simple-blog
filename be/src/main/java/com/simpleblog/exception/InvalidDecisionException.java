package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** A decision request is malformed or breaks a rule, such as a DECIDED change from a status other than PENDING. Answered with 400. */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidDecisionException extends RuntimeException {

	public InvalidDecisionException(String message) {
		super(message);
	}

}
