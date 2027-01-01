package com.simpleblog.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The {@code TB_DECISION_EVENT} table: the history of issues and decisions. A row is never changed or removed. Its {@code id} ascends
 * with the order the events of a post were committed in, so it is the cursor of a reader following a post. {@code issueId} and
 * {@code decisionId} are logical references; the dates are KST.
 */
@Entity
@Table(name = "TB_DECISION_EVENT")
public class DecisionEvent {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "ISSUE_ID")
	private Long issueId;

	@Column(name = "DECISION_ID")
	private Long decisionId;

	@Column(name = "ACTION", length = 10, nullable = false)
	private DecisionAction action;

	/** The status of the decision right after this event; null for the raising of an issue. */
	@Column(name = "STATUS", length = 10)
	private DecisionStatus status;

	@Column(name = "CHANNEL", length = 10, nullable = false)
	private DecisionChannel channel;

	@Column(name = "ACTOR_KIND", length = 10, nullable = false)
	private AuthorKind actorKind;

	@Column(name = "ACTOR_ID")
	private Long actorId;

	@Column(name = "AGENT_NAME", length = 50)
	private String agentName;

	@Column(name = "CREATED_DATETIME")
	private LocalDateTime createdDatetime;

	protected DecisionEvent() {
	}

	/**
	 * An event of the issue, about {@code decisionId} (null for the raising of the issue), recorded by the actor at {@code now}.
	 * {@code status} is the status of the decision right after the event; null for the raising of the issue.
	 */
	public static DecisionEvent of(long issueId, Long decisionId, DecisionAction action, DecisionStatus status, DecisionActor actor,
			LocalDateTime now) {
		DecisionEvent event = new DecisionEvent();
		event.issueId = issueId;
		event.decisionId = decisionId;
		event.action = action;
		event.status = status;
		event.channel = actor.channel();
		event.actorKind = actor.kind();
		event.actorId = actor.userId();
		event.agentName = actor.agentName();
		event.createdDatetime = now;
		return event;
	}

	public Long id() {
		return this.id;
	}

	public Long issueId() {
		return this.issueId;
	}

	public Long decisionId() {
		return this.decisionId;
	}

	public DecisionAction action() {
		return this.action;
	}

	/** The status of the decision right after this event; null for the raising of an issue. */
	public DecisionStatus status() {
		return this.status;
	}

	public DecisionChannel channel() {
		return this.channel;
	}

	public AuthorKind actorKind() {
		return this.actorKind;
	}

	public Long actorId() {
		return this.actorId;
	}

	public String agentName() {
		return this.agentName;
	}

	public LocalDateTime createdDatetime() {
		return this.createdDatetime;
	}

}
