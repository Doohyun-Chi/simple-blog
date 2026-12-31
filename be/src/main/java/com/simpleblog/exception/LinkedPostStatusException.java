package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * A post listed in a circle stays private: an update that carries a status is answered with 409, and nothing is saved. The status
 * changes only when the post is unlinked from every circle.
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class LinkedPostStatusException extends RuntimeException {

	public LinkedPostStatusException(long postId) {
		super("The post " + postId + " is listed in a circle; its status changes only when it is unlinked from every circle");
	}

}
