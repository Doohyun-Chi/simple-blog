package com.simpleblog.dto;

import java.time.LocalDateTime;

import com.simpleblog.entity.AuthorKind;
import com.simpleblog.entity.DecisionAction;
import com.simpleblog.entity.DecisionChannel;

/** One event of an issue, as be/apispec.yaml describes {@code DecisionEvent}. */
public record DecisionEventView(Long id, Long decisionId, DecisionAction action, DecisionChannel channel, AuthorKind actorKind,
		String actor, String agentName, LocalDateTime createdDate) {
}
