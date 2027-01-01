package com.simpleblog.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The {@code TB_DECISION} table: a decision or an opinion of an issue. Its text is never edited and a change is a new row; only
 * {@link #moveTo} changes the status, and the moves are those of {@link DecisionStatus}. {@code issueId} is a logical reference to
 * TB_DECISION_ISSUE; the dates are KST.
 */
@Entity
@Table(name = "TB_DECISION")
public class Decision {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "ISSUE_ID")
	private Long issueId;

	@Column(name = "CONTENT", length = 4000, nullable = false)
	private String content;

	@Column(name = "RATIONALE", length = 4000)
	private String rationale;

	@Column(name = "CONTEXT_ANCHOR", length = 255)
	private String contextAnchor;

	@Column(name = "CONTEXT_VERSION")
	private Long contextVersion;

	@Column(name = "STATUS", length = 10, nullable = false)
	private DecisionStatus status;

	@Column(name = "AUTHOR_KIND", length = 10, nullable = false)
	private AuthorKind authorKind;

	@Column(name = "AUTHOR_ID")
	private Long authorId;

	@Column(name = "AGENT_NAME", length = 50)
	private String agentName;

	@Column(name = "CREATED_DATETIME")
	private LocalDateTime createdDatetime;

	protected Decision() {
	}

	/** A new row of the issue with the draft's text, written by the actor at {@code now}. */
	public static Decision of(long issueId, DecisionDraft draft, DecisionActor actor, LocalDateTime now) {
		Decision row = new Decision();
		row.issueId = issueId;
		row.content = draft.content();
		row.rationale = draft.rationale();
		row.contextAnchor = draft.contextAnchor();
		row.contextVersion = draft.contextVersion();
		row.status = draft.status();
		row.authorKind = actor.kind();
		row.authorId = actor.userId();
		row.agentName = actor.rowAgentName();
		row.createdDatetime = now;
		return row;
	}

	/** Sets the status to {@code next}, which {@link DecisionStatus#moveTo} has allowed. */
	public void moveTo(DecisionStatus next) {
		this.status = next;
	}

	public Long id() {
		return this.id;
	}

	public Long issueId() {
		return this.issueId;
	}

	public String content() {
		return this.content;
	}

	public String rationale() {
		return this.rationale;
	}

	public String contextAnchor() {
		return this.contextAnchor;
	}

	public Long contextVersion() {
		return this.contextVersion;
	}

	public DecisionStatus status() {
		return this.status;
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

}
