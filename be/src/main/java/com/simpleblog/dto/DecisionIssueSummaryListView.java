package com.simpleblog.dto;

import java.util.List;

/** The MCP list of the issues of a post, as mcpapispec.yaml describes {@code DecisionIssueSummaries}. */
public record DecisionIssueSummaryListView(List<DecisionIssueSummaryView> issues) {
}
