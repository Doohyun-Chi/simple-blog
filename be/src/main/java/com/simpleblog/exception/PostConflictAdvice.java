package com.simpleblog.exception;

import com.simpleblog.dto.PostConflict;
import com.simpleblog.service.PostService;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Answers a save of an out of date post with 409 and the latest post. The version check of the service raises
 * {@link PostConflictException}; a save that raced another one between its read and its write fails in Hibernate's versioned
 * UPDATE instead, and the post to answer is read again in a transaction of its own.
 */
@RestControllerAdvice
public class PostConflictAdvice {

	private final PostService postService;

	public PostConflictAdvice(PostService postService) {
		this.postService = postService;
	}

	@ExceptionHandler(PostConflictException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public PostConflict conflictOf(PostConflictException ex) {
		return ex.latest();
	}

	@ExceptionHandler(ObjectOptimisticLockingFailureException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public PostConflict conflictOf(ObjectOptimisticLockingFailureException ex) {
		return this.postService.latestOf(ex.getIdentifier());
	}

}
