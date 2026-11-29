package com.simpleblog.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The {@code TB_POST_SOCIAL} table, see be/DBSCHEMA.md: one user's like of one post. It keeps the key and the time (UTC) of
 * the request last applied to it, so a late request older than that is ignored. A cancelled like stays as not valid until
 * the hourly cleanup removes it.
 */
@Entity
@Table(name = "TB_POST_SOCIAL")
public class PostSocial {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "POST_ID")
	private Long postId;

	@Column(name = "USER_ID")
	private Long userId;

	@Column(name = "ISSUED_KEY")
	private String issuedKey;

	@Column(name = "IS_VALID")
	private boolean valid;

	@Column(name = "REQUESTED_DATETIME")
	private LocalDateTime requestedAt;

	protected PostSocial() {
	}

	/** The row of a user's first request about a post, not valid until a like is applied to it. */
	public static PostSocial of(long postId, long userId) {
		PostSocial social = new PostSocial();
		social.postId = postId;
		social.userId = userId;
		return social;
	}

	/** Whether a request made at this time (UTC) comes after the one last applied; always for a new row. */
	public boolean precededBy(LocalDateTime requestedAt) {
		return this.requestedAt == null || requestedAt.isAfter(this.requestedAt);
	}

	/** Applies a request: its key and time, and whether the like stands. */
	public void apply(String issuedKey, boolean valid, LocalDateTime requestedAt) {
		this.issuedKey = issuedKey;
		this.valid = valid;
		this.requestedAt = requestedAt;
	}

	public String issuedKey() {
		return this.issuedKey;
	}

	/** Whether the like stands. */
	public boolean valid() {
		return this.valid;
	}

}
