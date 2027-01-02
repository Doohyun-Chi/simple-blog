package com.simpleblog.entity;

import java.time.LocalDateTime;

import com.simpleblog.dto.ChangeActor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * One alert of one user: the {@code TB_USER_INBOX} table of DBSCHEMA.md. A body change waits (no {@code publishedDatetime}) until it is
 * merged; the rest are shown at once. Read and unread are kept as {@code readDatetime}.
 */
@Entity
@Table(name = "TB_USER_INBOX")
public class NotificationInbox {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "USER_ID", nullable = false)
	private Long userId;

	@Column(name = "POST_ID")
	private Long postId;

	@Column(name = "ACTOR_ID", nullable = false)
	private Long actorId;

	@Column(name = "ACTOR_KIND", length = 10, nullable = false)
	private AuthorKind actorKind;

	@Column(name = "CREATED_DATETIME", nullable = false)
	private LocalDateTime createdDatetime;

	@Column(name = "PUBLISHED_DATETIME")
	private LocalDateTime publishedDatetime;

	@Column(name = "READ_DATETIME")
	private LocalDateTime readDatetime;

	@Column(name = "TITLE", length = 100, nullable = false)
	private String title;

	@Column(name = "MESSAGE", columnDefinition = "TEXT", nullable = false)
	private String message;

	protected NotificationInbox() {
	}

	/** An alert of {@code title} for {@code userId}; {@code publishedAt} null keeps it waiting to be merged. */
	public static NotificationInbox of(long userId, Long postId, ChangeActor actor, NotificationTitle title, String message,
			LocalDateTime now, LocalDateTime publishedAt) {
		NotificationInbox alert = new NotificationInbox();
		alert.userId = userId;
		alert.postId = postId;
		alert.actorId = actor.userId();
		alert.actorKind = actor.kind();
		alert.createdDatetime = now;
		alert.publishedDatetime = publishedAt;
		alert.title = title.text();
		alert.message = message;
		return alert;
	}

	/** Shows a waiting alert at {@code now}. */
	public void publish(LocalDateTime now) {
		this.publishedDatetime = now;
	}

	/** Takes the content of a later change of the same body merged into this alert: its time and message. */
	public void mergeLater(LocalDateTime created, String newMessage) {
		this.createdDatetime = created;
		this.message = newMessage;
	}

	/** Marks it read at {@code now}; an alert already read keeps its first time. */
	public void markRead(LocalDateTime now) {
		if (this.readDatetime == null) {
			this.readDatetime = now;
		}
	}

	/** Marks it unread again. */
	public void markUnread() {
		this.readDatetime = null;
	}

	public boolean isPublished() {
		return this.publishedDatetime != null;
	}

	public boolean isRead() {
		return this.readDatetime != null;
	}

	public Long id() {
		return this.id;
	}

	public Long userId() {
		return this.userId;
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

	public LocalDateTime createdDatetime() {
		return this.createdDatetime;
	}

	public LocalDateTime publishedDatetime() {
		return this.publishedDatetime;
	}

	public LocalDateTime readDatetime() {
		return this.readDatetime;
	}

	public String title() {
		return this.title;
	}

	public String message() {
		return this.message;
	}

}
