package com.simpleblog.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The {@code TB_WORKLOG} table: one piece of work on an architecture document, from its opening until a person completes it. A post has
 * at most one OPEN worklog. The dates are KST, in whole seconds; the totals are set at the completion.
 */
@Entity
@Table(name = "TB_WORKLOG")
public class Worklog {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "POST_ID")
	private Long postId;

	@Column(name = "POST_TITLE", length = 130, nullable = false)
	private String postTitle;

	@Column(name = "TITLE", length = 200, nullable = false)
	private String title;

	@Column(name = "STATUS", length = 10, nullable = false)
	private WorklogStatus status;

	@Column(name = "CREATED_DATETIME")
	private LocalDateTime createdDatetime;

	@Column(name = "COMPLETED_USER_ID")
	private Long completedUserId;

	@Column(name = "COMPLETED_CHANNEL", length = 10)
	private DecisionChannel completedChannel;

	@Column(name = "COMPLETED_DATETIME")
	private LocalDateTime completedDatetime;

	@Column(name = "TOTAL_SECONDS")
	private Long totalSeconds;

	@Column(name = "WORKED_SECONDS")
	private Long workedSeconds;

	protected Worklog() {
	}

	/** A new OPEN worklog of the post, opened by {@code now}. */
	public static Worklog open(long postId, String postTitle, String title, LocalDateTime now) {
		Worklog worklog = new Worklog();
		worklog.postId = postId;
		worklog.postTitle = postTitle;
		worklog.title = title;
		worklog.status = WorklogStatus.OPEN;
		worklog.createdDatetime = now;
		return worklog;
	}

	/** Completes the worklog: the person and the channel that decided it, and the totals computed at that moment. */
	public void complete(long userId, DecisionChannel channel, LocalDateTime now, long total, long worked) {
		this.status = WorklogStatus.COMPLETED;
		this.completedUserId = userId;
		this.completedChannel = channel;
		this.completedDatetime = now;
		this.totalSeconds = total;
		this.workedSeconds = worked;
	}

	public Long id() {
		return this.id;
	}

	public Long postId() {
		return this.postId;
	}

	public String postTitle() {
		return this.postTitle;
	}

	public String title() {
		return this.title;
	}

	public WorklogStatus status() {
		return this.status;
	}

	public LocalDateTime createdDatetime() {
		return this.createdDatetime;
	}

	public Long completedUserId() {
		return this.completedUserId;
	}

	public DecisionChannel completedChannel() {
		return this.completedChannel;
	}

	public LocalDateTime completedDatetime() {
		return this.completedDatetime;
	}

	public Long totalSeconds() {
		return this.totalSeconds;
	}

	public Long workedSeconds() {
		return this.workedSeconds;
	}

}
