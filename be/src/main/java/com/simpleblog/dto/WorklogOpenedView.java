package com.simpleblog.dto;

/** The answer of open_worklog: the OPEN worklog, and whether this call opened it. */
public record WorklogOpenedView(long worklogId, String title, boolean created) {
}
