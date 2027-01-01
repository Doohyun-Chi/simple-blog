package com.simpleblog.dto;

/** The body of a status change, as be/apispec.yaml describes {@code DecisionStatusInput}; replacement is for REVOKED only. */
public record DecisionStatusInput(String currentStatus, String status, DecisionReplacementInput replacement) {
}
