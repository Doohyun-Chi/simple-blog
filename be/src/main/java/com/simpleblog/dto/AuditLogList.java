package com.simpleblog.dto;

import java.util.List;

/** The page of the audit log of a circle, newest first; {@code logs} is empty when no row matches. */
public record AuditLogList(List<AuditLog> logs) {
}
