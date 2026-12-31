package com.simpleblog.dto;

/**
 * A read of a post, written in a transaction of its own. {@code open} is true for a published post: such a read is recorded only when
 * a circle lists the post, while a draft or private post is recorded in any case.
 */
public record AuditReadEvent(AuditEvent event, boolean open) {
}
