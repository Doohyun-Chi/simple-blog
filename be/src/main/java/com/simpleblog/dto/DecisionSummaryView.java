package com.simpleblog.dto;

import com.simpleblog.entity.DecisionStatus;

/** The live decision of an issue as the MCP summary shows it: its id, content and status. */
public record DecisionSummaryView(Long id, String content, DecisionStatus status) {
}
