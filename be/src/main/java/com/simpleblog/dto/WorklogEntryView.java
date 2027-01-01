package com.simpleblog.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.simpleblog.entity.StallReason;
import com.simpleblog.entity.WorklogEntryKind;
import com.simpleblog.entity.WorklogStage;

/** One interval of a timeline, as be/apispec.yaml describes {@code WorklogEntry}. The session of an agent is not part of it. */
public record WorklogEntryView(Long id, WorklogEntryKind kind, WorklogStage stage, String summary, StallReason stallReason, String actor,
		String agentName, LocalDateTime startedDate, LocalDateTime endedDate, long durationSeconds, Long activeSeconds,
		List<WorklogUsageView> usage, List<WorklogRefView> refs) {
}
