package com.simpleblog.dto;

/** The calls and tokens of one model of an AGENT entry. */
public record WorkUsageInput(String model, long callCount, long outputTokens, long cacheReadTokens, long cacheWriteTokens,
		long uncachedInputTokens) {
}
