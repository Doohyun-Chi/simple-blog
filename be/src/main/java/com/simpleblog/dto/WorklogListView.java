package com.simpleblog.dto;

import java.util.List;

/** The worklogs of a post, newest first, as be/apispec.yaml describes {@code WorklogList}. */
public record WorklogListView(List<WorklogSummaryView> worklogs) {
}
