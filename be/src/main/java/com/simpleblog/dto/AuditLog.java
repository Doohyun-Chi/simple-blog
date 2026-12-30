package com.simpleblog.dto;

import java.time.LocalDateTime;

import com.simpleblog.entity.AuditAction;
import com.simpleblog.entity.AuditChannel;
import com.simpleblog.entity.AuthorKind;
import com.simpleblog.entity.CircleAuditLog;

/** One row of the audit log of a circle, see {@code AuditLog} in the API spec. */
public record AuditLog(long id, long circleId, Long postId, long actorId, AuthorKind actorKind, String keyTail, AuditChannel channel,
		AuditAction action, Long targetId, String detail, LocalDateTime createdDate) {

	public static AuditLog of(CircleAuditLog row) {
		return new AuditLog(row.id(), row.circleId(), row.postId(), row.actorId(), row.actorKind(), row.keyTail(), row.channel(),
				row.action(), row.targetId(), row.detail(), row.createdAt());
	}

}
