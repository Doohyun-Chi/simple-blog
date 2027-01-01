package com.simpleblog.dto;

/** The calls and tokens of one model of an AGENT entry. */
public record WorkUsageInput(String model, long callCount, long outputTokens, long cacheReadTokens, long cacheWriteTokens,
		long uncachedInputTokens) {

	/** The model without its surrounding spaces, so that "a" and "a " are one model. */
	public WorkUsageInput {
		model = model == null ? null : model.strip();
	}

}
