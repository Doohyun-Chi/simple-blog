package com.simpleblog.exception;

import com.simpleblog.dto.DecisionIssueView;

/**
 * The decision state differs from what the request expected, or a live decision already exists. Answered with 409 and the issue as
 * it is now, see {@link DecisionConflictAdvice}.
 */
public class DecisionConflictException extends RuntimeException {

	private final DecisionIssueView issue;

	public DecisionConflictException(String message, DecisionIssueView issue) {
		super(message);
		this.issue = issue;
	}

	public DecisionIssueView issue() {
		return this.issue;
	}

}
