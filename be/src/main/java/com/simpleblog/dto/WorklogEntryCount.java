package com.simpleblog.dto;

/** The number of entries of one worklog, for the list of a post. */
public record WorklogEntryCount(long worklogId, long count) {
}
