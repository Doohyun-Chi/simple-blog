package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** No notification of the signed-in user has this id, or it is not published yet. Answered with 404. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class NotificationNotFoundException extends RuntimeException {

	public NotificationNotFoundException(long id) {
		super("No notification has the id " + id);
	}

}
