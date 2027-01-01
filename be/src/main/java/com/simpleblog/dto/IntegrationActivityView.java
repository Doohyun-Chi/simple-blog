package com.simpleblog.dto;

/**
 * The activity of the architecture integration: how many decisions wait for approval, how many are decided but not applied, and whether
 * an OPEN worklog exists (1 or 0).
 */
public record IntegrationActivityView(long pendingDecisions, long unappliedDecisions, long openWorklogs) {
}
