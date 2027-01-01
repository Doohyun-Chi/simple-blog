package com.simpleblog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** The {@code TB_WORKLOG_REF} table: what an entry rests on, several per entry. A row is never changed or removed. */
@Entity
@Table(name = "TB_WORKLOG_REF")
public class WorklogRef {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "ENTRY_ID")
	private Long entryId;

	@Column(name = "KIND", length = 10, nullable = false)
	private WorklogRefKind kind;

	@Column(name = "REF_VALUE", length = 500)
	private String refValue;

	@Column(name = "DECISION_ID")
	private Long decisionId;

	protected WorklogRef() {
	}

	public static WorklogRef of(long entryId, WorklogRefKind kind, String refValue, Long decisionId) {
		WorklogRef ref = new WorklogRef();
		ref.entryId = entryId;
		ref.kind = kind;
		ref.refValue = refValue;
		ref.decisionId = decisionId;
		return ref;
	}

	public Long id() {
		return this.id;
	}

	public Long entryId() {
		return this.entryId;
	}

	public WorklogRefKind kind() {
		return this.kind;
	}

	public String refValue() {
		return this.refValue;
	}

	public Long decisionId() {
		return this.decisionId;
	}

}
