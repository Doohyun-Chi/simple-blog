package com.simpleblog.component;

/** The named arguments of the worklog tools, as mcpapispec.yaml names them. The slug is {@link PostKeyArgument#SLUG}. */
public enum WorklogArgument implements McpArgument {

	WORKLOG_ID("worklogId"),
	TITLE("title"),
	KIND("kind"),
	STAGE("stage"),
	SUMMARY("summary"),
	STARTED_DATE("startedDate"),
	ENDED_DATE("endedDate"),
	SESSION_ID("sessionId"),
	ACTIVE_SECONDS("activeSeconds"),
	USAGE("usage"),
	REFS("refs"),
	VALUE("value"),
	MODEL("model"),
	CALL_COUNT("callCount"),
	OUTPUT_TOKENS("outputTokens"),
	CACHE_READ_TOKENS("cacheReadTokens"),
	CACHE_WRITE_TOKENS("cacheWriteTokens"),
	UNCACHED_INPUT_TOKENS("uncachedInputTokens"),
	GAP_REASONS("gapReasons"),
	REASON("reason");

	private final String code;

	WorklogArgument(String code) {
		this.code = code;
	}

	@Override
	public String code() {
		return this.code;
	}

}
