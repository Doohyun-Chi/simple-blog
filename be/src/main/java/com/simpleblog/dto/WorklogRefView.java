package com.simpleblog.dto;

import com.simpleblog.entity.WorklogRefKind;

/** A reference of an entry or a gap, as be/apispec.yaml describes {@code WorklogRef}. */
public record WorklogRefView(WorklogRefKind kind, String value, Long decisionId, Long issueId, Integer issueNumber, String question) {
}
