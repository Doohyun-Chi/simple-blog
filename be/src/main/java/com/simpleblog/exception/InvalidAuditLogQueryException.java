package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** The audit log filters or paging break the spec: from later than to, or a limit or offset out of range. Answered with 400. */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidAuditLogQueryException extends RuntimeException {

	public InvalidAuditLogQueryException(String message) {
		super(message);
	}

}
