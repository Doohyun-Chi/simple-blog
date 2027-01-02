package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** A limit, an offset or a read flag outside what the notifications accept. Answered with 400. */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidNotificationException extends RuntimeException {

	public InvalidNotificationException(String message) {
		super(message);
	}

}
