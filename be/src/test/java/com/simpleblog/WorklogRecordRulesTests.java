package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.List;

import com.simpleblog.component.WorklogAgents;
import com.simpleblog.component.WorklogRecordRules;
import com.simpleblog.component.WorklogSpan;
import com.simpleblog.component.WorklogTimes;
import com.simpleblog.dto.WorkRecordInput;
import com.simpleblog.dto.WorkRefInput;
import com.simpleblog.dto.WorkUsageInput;
import com.simpleblog.entity.WorklogEntry;
import com.simpleblog.entity.WorklogEntryKind;
import com.simpleblog.entity.WorklogRefKind;
import com.simpleblog.entity.WorklogStage;
import com.simpleblog.entity.WorklogUsage;
import com.simpleblog.entity.WorkedInterval;
import com.simpleblog.exception.InvalidWorklogException;
import org.junit.jupiter.api.Test;

/** The rules of a recorded entry and the reading of its times, on inline data. No database. */
class WorklogRecordRulesTests {

	private static final LocalDateTime NOW = LocalDateTime.parse("2026-06-01T10:00:00");

	@Test
	void anEndMustComeAfterItsStartAndNotMoreThan60SecondsAhead() {
		assertThatThrownBy(() -> WorklogRecordRules.spanOf(at("10:00:00"), at("10:00:00"), NOW))
			.isInstanceOf(InvalidWorklogException.class);
		assertThatThrownBy(() -> WorklogRecordRules.spanOf(at("10:00:00"), at("10:01:01"), NOW))
			.isInstanceOf(InvalidWorklogException.class);
		assertThat(WorklogRecordRules.spanOf(at("09:00:00"), at("10:01:00"), NOW).seconds()).isEqualTo(61 * 60);
	}

	@Test
	void anIntervalAcrossMidnightHasItsLength() {
		WorklogSpan span = WorklogRecordRules.spanOf(LocalDateTime.parse("2026-05-31T23:50:00"), LocalDateTime.parse("2026-06-01T00:10:00"),
				NOW);
		assertThat(span.seconds()).isEqualTo(20 * 60);
	}

	@Test
	void anAgentNeedsItsSessionActiveTimeAndUsageAndAHumanTakesNone() {
		WorklogSpan span = new WorklogSpan(at("09:00:00"), at("09:10:00"));
		assertThatThrownBy(() -> WorklogRecordRules.checkKind(input(WorklogEntryKind.AGENT, null, null, null, null), span))
			.isInstanceOf(InvalidWorklogException.class);
		assertThatThrownBy(() -> WorklogRecordRules.checkKind(input(WorklogEntryKind.HUMAN, "s1", null, null, null), span))
			.isInstanceOf(InvalidWorklogException.class);
		assertThatThrownBy(() -> WorklogRecordRules.checkKind(input(WorklogEntryKind.AGENT, "s1", 601L, List.of(usage("m")), null), span))
			.isInstanceOf(InvalidWorklogException.class);
	}

	@Test
	void aModelGivenTwiceIsRefused() {
		WorklogSpan span = new WorklogSpan(at("09:00:00"), at("09:10:00"));
		assertThatThrownBy(() -> WorklogRecordRules.checkKind(
				input(WorklogEntryKind.AGENT, "s1", 60L, List.of(usage("m"), usage("m")), null), span))
			.isInstanceOf(InvalidWorklogException.class);
	}

	@Test
	void aPrIsAnHttpsUrlAndACommitIsAHexHash() {
		assertThatThrownBy(() -> WorklogRecordRules.checkRefs(List.of(ref(WorklogRefKind.PR, "javascript:alert(1)", null))))
			.isInstanceOf(InvalidWorklogException.class);
		assertThatThrownBy(() -> WorklogRecordRules.checkRefs(List.of(ref(WorklogRefKind.PR, "http://example.com/pr/1", null))))
			.isInstanceOf(InvalidWorklogException.class);
		assertThatThrownBy(() -> WorklogRecordRules.checkRefs(List.of(ref(WorklogRefKind.COMMIT, "not-hex-hash", null))))
			.isInstanceOf(InvalidWorklogException.class);
		assertThatThrownBy(() -> WorklogRecordRules.checkRefs(List.of(ref(WorklogRefKind.COMMIT, "abc123", null))))
			.isInstanceOf(InvalidWorklogException.class);
		WorklogRecordRules.checkRefs(List.of(ref(WorklogRefKind.PR, "https://github.com/o/r/pull/1", null),
				ref(WorklogRefKind.COMMIT, "abc1234", null), ref(WorklogRefKind.DECISION, null, 9001L)));
	}

	@Test
	void aDecisionReferenceNeedsItsDecisionAndNoValue() {
		assertThatThrownBy(() -> WorklogRecordRules.checkRefs(List.of(ref(WorklogRefKind.DECISION, null, null))))
			.isInstanceOf(InvalidWorklogException.class);
		assertThatThrownBy(() -> WorklogRecordRules.checkRefs(List.of(ref(WorklogRefKind.DECISION, "x", 9001L))))
			.isInstanceOf(InvalidWorklogException.class);
	}

	@Test
	void theTimesAreKstInWholeSeconds() {
		assertThat(WorklogTimes.kstOf("2026-06-01T01:00:00.987Z")).isEqualTo(at("10:00:00"));
		assertThat(WorklogTimes.kstOf("2026-06-01T10:00:00+09:00")).isEqualTo(at("10:00:00"));
	}

	@Test
	void theAgentsAreSummedPerAgentAndModel() {
		WorklogEntry first = WorklogEntry.agent(1L, new WorkedInterval(WorklogStage.BE, "a", "architect", at("09:00:00"), at("09:10:00")),
				1L, "s1", 400L, NOW);
		WorklogEntry second = WorklogEntry.agent(1L, new WorkedInterval(WorklogStage.FE, "b", "architect", at("09:10:00"),
				at("09:20:00")), 1L, "s1", 500L, NOW);
		List<WorklogUsage> usage = List.of(WorklogUsage.of(10L, "m", 2, 5, 1, 1, 3), WorklogUsage.of(11L, "m", 3, 7, 2, 0, 4));
		var agents = WorklogAgents.agentsOf(List.of(first, second), usage);
		assertThat(agents).hasSize(1);
		assertThat(agents.getFirst().durationSeconds()).isEqualTo(20 * 60);
		assertThat(agents.getFirst().activeSeconds()).isEqualTo(900);
	}

	private static LocalDateTime at(String time) {
		return LocalDateTime.parse("2026-06-01T" + time);
	}

	private static WorkRecordInput input(WorklogEntryKind kind, String session, Long active, List<WorkUsageInput> usage,
			List<WorkRefInput> refs) {
		return new WorkRecordInput(kind, WorklogStage.BE, "s", "architect", at("09:00:00"), at("09:10:00"), session, active, usage,
				refs);
	}

	private static WorkUsageInput usage(String model) {
		return new WorkUsageInput(model, 1, 1, 1, 1, 1);
	}

	private static WorkRefInput ref(WorklogRefKind kind, String value, Long decisionId) {
		return new WorkRefInput(kind, value, decisionId);
	}

}
