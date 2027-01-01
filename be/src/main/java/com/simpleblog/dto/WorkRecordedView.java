package com.simpleblog.dto;

/** The answer of record_work: the worklog and the new entry. */
public record WorkRecordedView(long worklogId, long entryId) {
}
