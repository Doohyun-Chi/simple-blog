package com.simpleblog.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The {@code TB_CIRCLE_AUDIT_LOG} table: one row per change of a circle, a post in it or a comment (architecture-for-circle, #112).
 * {@code circleId}, {@code postId} and {@code targetId} are logical references and are null when they do not apply; {@code keyTail}
 * is set only for a change made with an MCP key. {@code createdAt} is KST.
 */
@Entity
@Table(name = "TB_CIRCLE_AUDIT_LOG")
public class CircleAuditLog {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "CIRCLE_ID")
	private Long circleId;

	@Column(name = "POST_ID")
	private Long postId;

	@Column(name = "ACTOR_ID", nullable = false)
	private Long actorId;

	@Column(name = "ACTOR_KIND", length = 10, nullable = false)
	private AuthorKind actorKind;

	@Column(name = "KEY_TAIL", length = 6)
	private String keyTail;

	@Column(name = "CHANNEL", length = 10, nullable = false)
	private AuditChannel channel;

	@Column(name = "ACTION", length = 40, nullable = false)
	private AuditAction action;

	@Column(name = "TARGET_ID")
	private Long targetId;

	@Column(name = "DETAIL", length = 1000)
	private String detail;

	@Column(name = "CREATED_DATETIME", nullable = false)
	private LocalDateTime createdAt;

	protected CircleAuditLog() {
	}

	/** A row of a change; {@code who} holds the actor, the channel and the key tail of the request that made it. */
	public static CircleAuditLog of(AuditWho who, Long circleId, Long postId, Long targetId, AuditAction action, String detail,
			LocalDateTime now) {
		CircleAuditLog row = new CircleAuditLog();
		row.circleId = circleId;
		row.postId = postId;
		row.actorId = who.userId();
		row.actorKind = who.kind();
		row.keyTail = who.keyTail();
		row.channel = who.channel();
		row.action = action;
		row.targetId = targetId;
		row.detail = detail;
		row.createdAt = now;
		return row;
	}

	public Long id() {
		return this.id;
	}

	public Long circleId() {
		return this.circleId;
	}

	public Long postId() {
		return this.postId;
	}

	public Long actorId() {
		return this.actorId;
	}

	public AuthorKind actorKind() {
		return this.actorKind;
	}

	public String keyTail() {
		return this.keyTail;
	}

	public AuditChannel channel() {
		return this.channel;
	}

	public AuditAction action() {
		return this.action;
	}

	public Long targetId() {
		return this.targetId;
	}

	public String detail() {
		return this.detail;
	}

	public LocalDateTime createdAt() {
		return this.createdAt;
	}

}
