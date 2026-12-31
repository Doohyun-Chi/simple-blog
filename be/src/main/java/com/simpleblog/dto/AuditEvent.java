package com.simpleblog.dto;

import com.simpleblog.entity.AuditAction;

/**
 * A change to write to the audit log (architecture-for-circle #113). It is published in the transaction of the change and written
 * there. {@code circleId} is set for a change to a circle; a change to a post carries {@code postId} only and is written for each
 * circle the post is linked to, or once without a circle when it is linked to none.
 */
public record AuditEvent(long userId, Long circleId, Long postId, Long targetId, AuditAction action, String detail) {

	public static AuditEvent ofCircle(long userId, long circleId, AuditAction action, Long targetId) {
		return new AuditEvent(userId, circleId, null, targetId, action, null);
	}

	public static AuditEvent ofPost(long userId, long postId, AuditAction action) {
		return new AuditEvent(userId, null, postId, null, action, null);
	}

	public static AuditEvent ofCirclePost(long userId, long circleId, long postId, AuditAction action) {
		return new AuditEvent(userId, circleId, postId, null, action, null);
	}

	public static AuditEvent ofComment(long userId, long postId, long commentId, AuditAction action) {
		return new AuditEvent(userId, null, postId, commentId, action, null);
	}

}
