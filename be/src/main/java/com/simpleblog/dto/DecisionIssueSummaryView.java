package com.simpleblog.dto;

/** One issue in the MCP list: the live decision or null, and where it is synced or null. */
public record DecisionIssueSummaryView(Long id, int number, String question, DecisionSummaryView decision, DecisionSyncView synced) {
}
