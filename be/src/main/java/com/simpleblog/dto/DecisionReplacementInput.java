package com.simpleblog.dto;

/** The decision that replaces a revoked one, as be/apispec.yaml describes {@code DecisionReplacement}. */
public record DecisionReplacementInput(String content, String rationale, String contextAnchor) {
}
