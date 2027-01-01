package com.simpleblog.entity;

/**
 * The text of a decision or an opinion to write: its status, content, and for a decision the rationale and the section it was decided
 * from, with the version of the post read for it. {@code rationale} and {@code contextAnchor} are null for a person who left them out.
 */
public record DecisionDraft(DecisionStatus status, String content, String rationale, String contextAnchor, Long contextVersion) {
}
