package com.simpleblog.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.simpleblog.entity.StallReason;

/** A stretch in which nobody worked, as be/apispec.yaml describes {@code WorklogGap}. */
public record WorklogGapView(LocalDateTime startedDate, LocalDateTime endedDate, StallReason reason, List<WorklogRefView> refs) {
}
