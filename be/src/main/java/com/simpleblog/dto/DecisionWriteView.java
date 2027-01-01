package com.simpleblog.dto;

import com.simpleblog.entity.DecisionStatus;

/** What an MCP write answered with, as mcpapispec.yaml describes {@code DecisionWrite}; decisionId and status are null for a raised issue. */
public record DecisionWriteView(Long issueId, int issueNumber, Long decisionId, DecisionStatus status, long eventId) {
}
