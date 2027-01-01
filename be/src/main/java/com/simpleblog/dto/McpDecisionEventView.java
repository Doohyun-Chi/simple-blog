package com.simpleblog.dto;

import com.simpleblog.entity.DecisionAction;
import com.simpleblog.entity.DecisionChannel;
import com.simpleblog.entity.DecisionStatus;

/** One event for an MCP client, with the current status of its decision, as mcpapispec.yaml describes {@code DecisionEvents}. */
public record McpDecisionEventView(Long id, Long issueId, Long decisionId, DecisionAction action, DecisionChannel channel,
		DecisionStatus status) {
}
