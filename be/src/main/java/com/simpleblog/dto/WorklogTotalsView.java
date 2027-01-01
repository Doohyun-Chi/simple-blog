package com.simpleblog.dto;

/** The totals of a worklog, as be/apispec.yaml describes {@code WorklogTotals}. */
public record WorklogTotalsView(long totalSeconds, long workedSeconds, long stalledSeconds) {
}
