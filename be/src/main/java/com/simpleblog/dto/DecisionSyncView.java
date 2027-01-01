package com.simpleblog.dto;

import java.time.LocalDateTime;

/** Where the final decision was written into the document, as be/apispec.yaml describes {@code DecisionSync}. */
public record DecisionSyncView(Long decisionId, String anchor, Long version, LocalDateTime syncedDate) {
}
