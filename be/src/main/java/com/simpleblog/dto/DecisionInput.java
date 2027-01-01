package com.simpleblog.dto;

/** The body of a new decision or opinion: status DECIDED or OPINION, as be/apispec.yaml describes {@code DecisionInput}. */
public record DecisionInput(String content, String rationale, String contextAnchor, String status) {
}
