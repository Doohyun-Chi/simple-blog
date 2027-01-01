package com.simpleblog.dto;

/** The activity of the architecture integration: how many decisions wait for approval. */
public record IntegrationActivityView(long pendingDecisions) {
}
