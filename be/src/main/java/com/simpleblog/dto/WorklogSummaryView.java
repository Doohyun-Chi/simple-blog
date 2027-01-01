package com.simpleblog.dto;

import java.time.LocalDateTime;

import com.simpleblog.entity.DecisionChannel;
import com.simpleblog.entity.WorklogStatus;

/** One worklog without its timeline, as be/apispec.yaml describes {@code WorklogSummary}. */
public record WorklogSummaryView(Long id, String title, WorklogStatus status, LocalDateTime createdDate, LocalDateTime completedDate,
		DecisionChannel completedChannel, String completedBy, long entryCount, WorklogTotalsView totals) {
}
