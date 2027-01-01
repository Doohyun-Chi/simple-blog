package com.simpleblog.exception;

import com.simpleblog.dto.WorklogView;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Answers a completion of a completed worklog with 409 and the worklog as it is, see be/apispec.yaml. */
@RestControllerAdvice
public class WorklogConflictAdvice {

	@ExceptionHandler(WorklogCompletedException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public WorklogView conflictOf(WorklogCompletedException ex) {
		return ex.view();
	}

}
