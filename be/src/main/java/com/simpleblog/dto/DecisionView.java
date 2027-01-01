package com.simpleblog.dto;

import java.time.LocalDateTime;

import com.simpleblog.entity.AuthorKind;
import com.simpleblog.entity.DecisionStatus;

/** One decision or opinion of an issue, as be/apispec.yaml describes {@code Decision}. */
public record DecisionView(Long id, String content, String rationale, String contextAnchor, Long contextVersion, DecisionStatus status,
		AuthorKind authorKind, String author, String agentName, LocalDateTime createdDate) {
}
