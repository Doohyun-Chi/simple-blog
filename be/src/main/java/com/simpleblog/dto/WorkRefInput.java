package com.simpleblog.dto;

import com.simpleblog.entity.WorklogRefKind;

/** A reference of a recorded entry: a commit or a pull request, or a decision of the post. */
public record WorkRefInput(WorklogRefKind kind, String value, Long decisionId) {
}
