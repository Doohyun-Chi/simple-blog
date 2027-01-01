package com.simpleblog.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.simpleblog.entity.AuthorKind;

/** One question with its decisions and events, as be/apispec.yaml describes {@code DecisionIssue}. {@code author} is the nick name or null. */
public record DecisionIssueView(Long id, int number, String question, AuthorKind authorKind, String author, String agentName,
		LocalDateTime createdDate, List<DecisionView> decisions, List<DecisionEventView> events, DecisionSyncView synced) {
}
