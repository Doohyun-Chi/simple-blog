package com.simpleblog.dto;

import java.time.LocalDateTime;

import com.simpleblog.entity.StallReason;

/** The reason the agent knows for the gap from {@code start} to {@code end}, as complete_worklog reads it. */
public record GapReasonInput(LocalDateTime start, LocalDateTime end, StallReason reason) {
}
