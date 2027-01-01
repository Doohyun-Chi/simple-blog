package com.simpleblog.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** One worklog with its timeline, as be/apispec.yaml describes {@code Worklog}: the summary, then the entries, agents and gaps. */
public record WorklogView(@JsonUnwrapped WorklogSummaryView summary, List<WorklogEntryView> entries, List<WorklogAgentView> agents,
		List<WorklogGapView> gaps) {
}
