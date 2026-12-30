package com.simpleblog.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The {@code TB_CIRCLE_INVITATION} table: a one-time invitation of an address to a circle. Only the SHA-256 hex of the token is kept.
 * {@code circleId} and {@code inviterUserId} are logical references. All times are KST.
 */
@Entity
@Table(name = "TB_CIRCLE_INVITATION")
public class CircleInvitation {

	/** How long an invitation stays usable, in days. */
	public static final int VALID_DAYS = 30;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "CIRCLE_ID")
	private Long circleId;

	@Column(name = "EMAIL")
	private String email;

	@Column(name = "TOKEN_HASH")
	private String tokenHash;

	@Column(name = "INVITER_USER_ID")
	private Long inviterUserId;

	@Column(name = "EXPIRES_DATETIME")
	private LocalDateTime expiresDatetime;

	@Column(name = "USED_DATETIME")
	private LocalDateTime usedDatetime;

	@Column(name = "CREATED_DATETIME")
	private LocalDateTime createdDatetime;

	protected CircleInvitation() {
	}

	/** A new invitation of the normalized address, valid for {@link #VALID_DAYS} days from {@code now}. */
	public static CircleInvitation of(long circleId, String email, String tokenHash, long inviterUserId, LocalDateTime now) {
		CircleInvitation invitation = new CircleInvitation();
		invitation.circleId = circleId;
		invitation.email = email;
		invitation.tokenHash = tokenHash;
		invitation.inviterUserId = inviterUserId;
		invitation.expiresDatetime = now.plusDays(VALID_DAYS);
		invitation.createdDatetime = now;
		return invitation;
	}

	/** Whether the invitation can still be accepted: not used yet and not expired at {@code now}. */
	public boolean isUsableAt(LocalDateTime now) {
		return this.usedDatetime == null && now.isBefore(this.expiresDatetime);
	}

	/** Marks the invitation as used at {@code now}; it cannot be accepted again. */
	public void markUsed(LocalDateTime now) {
		this.usedDatetime = now;
	}

	public Long id() {
		return this.id;
	}

	public Long circleId() {
		return this.circleId;
	}

	public String email() {
		return this.email;
	}

	public Long inviterUserId() {
		return this.inviterUserId;
	}

	public LocalDateTime expiresDatetime() {
		return this.expiresDatetime;
	}

	public LocalDateTime createdDatetime() {
		return this.createdDatetime;
	}

}
