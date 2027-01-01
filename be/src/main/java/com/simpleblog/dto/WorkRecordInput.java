package com.simpleblog.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.simpleblog.entity.WorklogEntryKind;
import com.simpleblog.entity.WorklogStage;

/**
 * One interval of work to record, as record_work of mcpapispec.yaml reads it. {@code sessionId}, {@code activeSeconds} and
 * {@code usage} are for AGENT only; a HUMAN entry has none of them.
 */
public record WorkRecordInput(WorklogEntryKind kind, WorklogStage stage, String summary, String agentName, LocalDateTime start,
		LocalDateTime end, String sessionId, Long activeSeconds, List<WorkUsageInput> usage, List<WorkRefInput> refs) {

	/** The session without its surrounding spaces. */
	public WorkRecordInput {
		sessionId = sessionId == null ? null : sessionId.strip();
	}

}
