package com.simpleblog.exception;

import com.simpleblog.dto.DecisionIssueView;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Answers a decision conflict with 409 and the issue as it is now, so the client can show the state it must agree with. */
@RestControllerAdvice
public class DecisionConflictAdvice {

	@ExceptionHandler(DecisionConflictException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public DecisionIssueView conflictOf(DecisionConflictException ex) {
		return ex.issue();
	}

}
