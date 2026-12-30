package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** An invitation mail could not be sent. Answered with 503; the pending invitations are kept, so the request can be sent again. */
@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class CircleMailException extends RuntimeException {

	public CircleMailException(String message) {
		super(message);
	}

}
