package com.simpleblog.dto;

import java.util.List;

/** The time and tokens of one agent, as be/apispec.yaml describes {@code WorklogAgent}. */
public record WorklogAgentView(String agentName, long durationSeconds, long activeSeconds, List<WorklogUsageView> usage) {
}
