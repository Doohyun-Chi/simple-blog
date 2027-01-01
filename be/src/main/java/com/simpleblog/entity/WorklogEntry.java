package com.simpleblog.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The {@code TB_WORKLOG_ENTRY} table: one interval of a worklog, never changed or removed. AGENT and HUMAN rows are recorded as the work
 * ends; STALLED rows are made at the completion. {@code sessionId} is never sent to a client.
 */
@Entity
@Table(name = "TB_WORKLOG_ENTRY")
public class WorklogEntry {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "WORKLOG_ID")
	private Long worklogId;

	@Column(name = "KIND", length = 10, nullable = false)
	private WorklogEntryKind kind;

	@Column(name = "STAGE", length = 20)
	private WorklogStage stage;

	@Column(name = "SUMMARY", length = 1000)
	private String summary;

	@Column(name = "STALL_REASON", length = 10)
	private StallReason stallReason;

	@Column(name = "ACTOR_ID")
	private Long actorId;

	@Column(name = "AGENT_NAME", length = 50)
	private String agentName;

	@Column(name = "SESSION_ID", length = 100)
	private String sessionId;

	@Column(name = "STARTED_DATETIME")
	private LocalDateTime startedDatetime;

	@Column(name = "ENDED_DATETIME")
	private LocalDateTime endedDatetime;

	@Column(name = "ACTIVE_SECONDS")
	private Long activeSeconds;

	@Column(name = "CREATED_DATETIME")
	private LocalDateTime createdDatetime;

	protected WorklogEntry() {
	}

	/** The work of an agent that ended: its stage, summary, session and active time, recorded by the key's user at {@code now}. */
	public static WorklogEntry agent(long worklogId, WorkedInterval work, long actorId, String sessionId, long activeSeconds,
			LocalDateTime now) {
		WorklogEntry entry = base(worklogId, WorklogEntryKind.AGENT, work, now);
		entry.stage = work.stage();
		entry.summary = work.summary();
		entry.actorId = actorId;
		entry.agentName = work.agentName();
		entry.sessionId = sessionId;
		entry.activeSeconds = activeSeconds;
		return entry;
	}

	/** The work of a person, recorded by the agent of the key that the person told. */
	public static WorklogEntry human(long worklogId, WorkedInterval work, long actorId, LocalDateTime now) {
		WorklogEntry entry = base(worklogId, WorklogEntryKind.HUMAN, work, now);
		entry.stage = work.stage();
		entry.summary = work.summary();
		entry.actorId = actorId;
		entry.agentName = work.agentName();
		return entry;
	}

	/** A gap made at the completion: nobody worked from {@code start} to {@code end}, for {@code reason}, or for none when null. */
	public static WorklogEntry stalled(long worklogId, LocalDateTime start, LocalDateTime end, StallReason reason, LocalDateTime now) {
		WorklogEntry entry = base(worklogId, WorklogEntryKind.STALLED, new WorkedInterval(null, null, null, start, end), now);
		entry.stallReason = reason;
		return entry;
	}

	private static WorklogEntry base(long worklogId, WorklogEntryKind kind, WorkedInterval work, LocalDateTime now) {
		WorklogEntry entry = new WorklogEntry();
		entry.worklogId = worklogId;
		entry.kind = kind;
		entry.startedDatetime = work.start();
		entry.endedDatetime = work.end();
		entry.createdDatetime = now;
		return entry;
	}

	public Long id() {
		return this.id;
	}

	public Long worklogId() {
		return this.worklogId;
	}

	public WorklogEntryKind kind() {
		return this.kind;
	}

	public WorklogStage stage() {
		return this.stage;
	}

	public String summary() {
		return this.summary;
	}

	public StallReason stallReason() {
		return this.stallReason;
	}

	public Long actorId() {
		return this.actorId;
	}

	public String agentName() {
		return this.agentName;
	}

	public String sessionId() {
		return this.sessionId;
	}

	public LocalDateTime startedDatetime() {
		return this.startedDatetime;
	}

	public LocalDateTime endedDatetime() {
		return this.endedDatetime;
	}

	public Long activeSeconds() {
		return this.activeSeconds;
	}

	public LocalDateTime createdDatetime() {
		return this.createdDatetime;
	}

}
