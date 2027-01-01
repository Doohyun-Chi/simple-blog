package com.simpleblog.dto;

import java.util.List;

/** The issues of a post in the order of the list, with the highest event id they were read at. */
public record DecisionIssueListView(List<DecisionIssueView> issues, long lastEventId) {
}
