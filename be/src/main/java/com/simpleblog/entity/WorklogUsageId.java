package com.simpleblog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** The key of a {@code TB_WORKLOG_USAGE} row: the entry and the model. */
@Embeddable
public record WorklogUsageId(@Column(name = "ENTRY_ID") Long entryId, @Column(name = "MODEL", length = 100) String model) {
}
