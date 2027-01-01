package com.simpleblog.dto;

import java.util.List;

/** The events after a cursor and the highest event id of the post. */
public record McpDecisionEventListView(List<McpDecisionEventView> events, long lastEventId) {
}
