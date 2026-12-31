package com.simpleblog.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** The signed-in user tried to change a field of a post they may only edit the body of. Answered with 403. */
@ResponseStatus(HttpStatus.FORBIDDEN)
public class NotEditableFieldException extends RuntimeException {

	public NotEditableFieldException(String slug) {
		super("Only the author or a Captain of a linked circle may change the title, slug, hashTags or status of: " + slug);
	}

}
