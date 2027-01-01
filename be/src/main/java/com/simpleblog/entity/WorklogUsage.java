package com.simpleblog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** The {@code TB_WORKLOG_USAGE} table: the calls and tokens of an AGENT entry, one row per model. A row is never changed or removed. */
@Entity
@Table(name = "TB_WORKLOG_USAGE")
public class WorklogUsage {

	@EmbeddedId
	private WorklogUsageId id;

	@Column(name = "CALL_COUNT", nullable = false)
	private long callCount;

	@Column(name = "OUTPUT_TOKENS", nullable = false)
	private long outputTokens;

	@Column(name = "CACHE_READ_TOKENS", nullable = false)
	private long cacheReadTokens;

	@Column(name = "CACHE_WRITE_TOKENS", nullable = false)
	private long cacheWriteTokens;

	@Column(name = "UNCACHED_INPUT_TOKENS", nullable = false)
	private long uncachedInputTokens;

	protected WorklogUsage() {
	}

	public static WorklogUsage of(long entryId, String model, long callCount, long outputTokens, long cacheReadTokens,
			long cacheWriteTokens, long uncachedInputTokens) {
		WorklogUsage usage = new WorklogUsage();
		usage.id = new WorklogUsageId(entryId, model);
		usage.callCount = callCount;
		usage.outputTokens = outputTokens;
		usage.cacheReadTokens = cacheReadTokens;
		usage.cacheWriteTokens = cacheWriteTokens;
		usage.uncachedInputTokens = uncachedInputTokens;
		return usage;
	}

	public WorklogUsageId id() {
		return this.id;
	}

	public long callCount() {
		return this.callCount;
	}

	public long outputTokens() {
		return this.outputTokens;
	}

	public long cacheReadTokens() {
		return this.cacheReadTokens;
	}

	public long cacheWriteTokens() {
		return this.cacheWriteTokens;
	}

	public long uncachedInputTokens() {
		return this.uncachedInputTokens;
	}

}
