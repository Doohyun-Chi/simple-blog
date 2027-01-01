package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * The architecture document, or the issue or decision asked for, is not there for the requester: no right to edit it, no
 * ARCHITECTURE integration, or no such row on it. All of them get this one answer, so none shows whether the document exists. 404.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class DecisionNotFoundException extends RuntimeException {

	public static final String MESSAGE = "No architecture document you may edit has this.";

	public DecisionNotFoundException() {
		super(MESSAGE);
	}

}
