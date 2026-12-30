package com.simpleblog.dto;

import java.time.LocalDate;

import com.simpleblog.entity.AuditAction;

/** The filters and paging of the audit log of a circle; the dates are KST and inclusive, a null filter keeps everything. */
public record AuditLogQuery(LocalDate from, LocalDate to, AuditAction action, Integer limit, int offset) {
}
