package com.simpleblog.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The {@code TB_DECISION_ISSUE} table: a question of an architecture document and the place its final decision was written into the
 * document. {@code postId} is a logical reference to TB_POST; the dates are KST. The {@code synced*} fields are set together by
 * {@link #sync} and cleared together by {@link #clearSync}.
 */
@Entity
@Table(name = "TB_DECISION_ISSUE")
public class DecisionIssue {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "POST_ID")
	private Long postId;

	@Column(name = "ISSUE_NUMBER", nullable = false)
	private Integer number;

	@Column(name = "POST_TITLE", length = 130, nullable = false)
	private String postTitle;

	@Column(name = "QUESTION", length = 1000, nullable = false)
	private String question;

	@Column(name = "AUTHOR_KIND", length = 10, nullable = false)
	private AuthorKind authorKind;

	@Column(name = "AUTHOR_ID")
	private Long authorId;

	@Column(name = "AGENT_NAME", length = 50)
	private String agentName;

	@Column(name = "CREATED_DATETIME")
	private LocalDateTime createdDatetime;

	@Column(name = "SYNCED_DECISION_ID")
	private Long syncedDecisionId;

	@Column(name = "SYNCED_ANCHOR", length = 255)
	private String syncedAnchor;

	@Column(name = "SYNCED_VERSION")
	private Long syncedVersion;

	@Column(name = "SYNCED_DATETIME")
	private LocalDateTime syncedDatetime;

	protected DecisionIssue() {
	}

	/** A question raised on the post at {@code now}, by the actor, with its number in the post; it starts with no decision. */
	public static DecisionIssue raise(long postId, int number, String postTitle, String question, DecisionActor actor, LocalDateTime now) {
		DecisionIssue issue = new DecisionIssue();
		issue.postId = postId;
		issue.number = number;
		issue.postTitle = postTitle;
		issue.question = question;
		issue.authorKind = actor.kind();
		issue.authorId = actor.userId();
		issue.agentName = actor.rowAgentName();
		issue.createdDatetime = now;
		return issue;
	}

	/** Records that the document holds {@code decisionId} in the section {@code anchor} of version {@code version}, at {@code now}. */
	public void sync(long decisionId, String anchor, long version, LocalDateTime now) {
		this.syncedDecisionId = decisionId;
		this.syncedAnchor = anchor;
		this.syncedVersion = version;
		this.syncedDatetime = now;
	}

	/** The document no longer holds a decision of this issue: the record is cleared. */
	public void clearSync() {
		this.syncedDecisionId = null;
		this.syncedAnchor = null;
		this.syncedVersion = null;
		this.syncedDatetime = null;
	}

	public Long id() {
		return this.id;
	}

	public Long postId() {
		return this.postId;
	}

	/** The number of the issue in its post, the one people see; it starts at 1 in each post. */
	public Integer number() {
		return this.number;
	}

	public String postTitle() {
		return this.postTitle;
	}

	public String question() {
		return this.question;
	}

	public AuthorKind authorKind() {
		return this.authorKind;
	}

	public Long authorId() {
		return this.authorId;
	}

	public String agentName() {
		return this.agentName;
	}

	public LocalDateTime createdDatetime() {
		return this.createdDatetime;
	}

	public Long syncedDecisionId() {
		return this.syncedDecisionId;
	}

	public String syncedAnchor() {
		return this.syncedAnchor;
	}

	public Long syncedVersion() {
		return this.syncedVersion;
	}

	public LocalDateTime syncedDatetime() {
		return this.syncedDatetime;
	}

}
