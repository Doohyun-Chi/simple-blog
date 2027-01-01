package com.simpleblog.exception;

import com.simpleblog.dto.WorklogView;

/**
 * The worklog is completed already: nothing may be completed again or recorded in it. The completion is answered with 409 and the
 * worklog as it is, see {@link WorklogConflictAdvice}.
 */
public class WorklogCompletedException extends RuntimeException {

	public static final String MESSAGE = "The worklog is completed already.";

	private final transient WorklogView view;

	public WorklogCompletedException(WorklogView view) {
		super(MESSAGE);
		this.view = view;
	}

	public WorklogView view() {
		return this.view;
	}

}
