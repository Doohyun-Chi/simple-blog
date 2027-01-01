package com.simpleblog.component;

/** A time a decision waited for a person: it was PENDING over {@code span}. */
public record WorklogWaiting(long decisionId, WorklogSpan span) {
}
