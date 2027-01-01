package com.simpleblog.dto;

/** The activity of the architecture integration: how many decisions wait for approval, and how many are decided but not applied. */
public record IntegrationActivityView(long pendingDecisions, long unappliedDecisions) {
}
