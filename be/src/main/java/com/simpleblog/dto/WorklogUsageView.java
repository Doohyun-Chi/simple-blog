package com.simpleblog.dto;

/** The calls and tokens of one model, as be/apispec.yaml describes {@code WorklogUsage}. */
public record WorklogUsageView(String model, long callCount, long outputTokens, long cacheReadTokens, long cacheWriteTokens,
		long uncachedInputTokens) {
}
