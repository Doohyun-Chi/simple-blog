package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;

import com.simpleblog.component.WorklogGapPlan;
import com.simpleblog.component.WorklogSpan;
import com.simpleblog.component.WorklogTimeline;
import com.simpleblog.component.WorklogWaiting;
import com.simpleblog.component.WorklogWaits;
import com.simpleblog.entity.DecisionAction;
import com.simpleblog.entity.DecisionActor;
import com.simpleblog.entity.DecisionEvent;
import com.simpleblog.entity.DecisionStatus;
import org.junit.jupiter.api.Test;

/** The timeline, gaps and totals of a worklog, and the waiting times of its decisions, on inline data. No database. */
class WorklogTimelineTests {

	private static final DecisionActor AGENT = DecisionActor.agent(1L, "architect");

	private static final DecisionActor PERSON = DecisionActor.person(1L);

	@Test
	void overlappingTouchingAndNestedSpansCountOnce() {
		List<WorklogSpan> worked = List.of(span("10:00:00", "10:10:00"), span("10:05:00", "10:20:00"), span("10:08:00", "10:09:00"),
				span("10:20:00", "10:30:00"));
		assertThat(WorklogTimeline.union(worked)).containsExactly(span("10:00:00", "10:30:00"));
		assertThat(WorklogTimeline.workedSecondsOf(worked)).isEqualTo(30 * 60);
		assertThat(WorklogTimeline.totalSecondsOf(worked)).isEqualTo(30 * 60);
	}

	@Test
	void noWorkMeansNoTotal() {
		assertThat(WorklogTimeline.totalSecondsOf(List.of())).isZero();
		assertThat(WorklogTimeline.workedSecondsOf(List.of())).isZero();
	}

	@Test
	void aGapOf119SecondsIsNotAGapAndOf120IsOne() {
		List<WorklogSpan> short119 = List.of(span("10:00:00", "10:10:00"), span("10:11:59", "10:20:00"));
		List<WorklogSpan> long120 = List.of(span("10:00:00", "10:10:00"), span("10:12:00", "10:20:00"));
		assertThat(WorklogTimeline.gapsOf(short119, List.of())).isEmpty();
		assertThat(WorklogTimeline.gapsOf(long120, List.of())).hasSize(1);
		assertThat(WorklogTimeline.gapsOf(long120, List.of()).getFirst().span()).isEqualTo(span("10:10:00", "10:12:00"));
	}

	@Test
	void aPendingTimeOverlappingAGapAtItsStartEndOrFullyMakesItADecisionGap() {
		List<WorklogSpan> worked = List.of(span("10:00:00", "10:10:00"), span("10:30:00", "10:40:00"));
		assertThat(gapWithWait(worked, "10:05:00", "10:15:00")).containsExactly(1L);
		assertThat(gapWithWait(worked, "10:25:00", "10:35:00")).containsExactly(1L);
		assertThat(gapWithWait(worked, "10:15:00", "10:25:00")).containsExactly(1L);
	}

	@Test
	void aPendingTimeThatOnlyTouchesTheGapDoesNotCount() {
		List<WorklogSpan> worked = List.of(span("10:00:00", "10:10:00"), span("10:30:00", "10:40:00"));
		assertThat(gapWithWait(worked, "09:00:00", "10:10:00")).isEmpty();
		assertThat(gapWithWait(worked, "10:30:00", "11:00:00")).isEmpty();
	}

	@Test
	void aDecisionRevokedByAPersonAfterTheAgentDecidedItWasNotWaiting() {
		List<DecisionEvent> log = List.of(
				event(DecisionAction.CREATE, DecisionStatus.DECIDED, AGENT, "10:00:00"),
				event(DecisionAction.REVOKE, DecisionStatus.REVOKED, PERSON, "10:20:00"));
		assertThat(WorklogWaits.of(log, at("11:00:00"))).isEmpty();
	}

	@Test
	void aPendingDecisionWaitsUntilItsNextEventOrUntilNow() {
		List<DecisionEvent> approved = List.of(
				event(DecisionAction.CREATE, DecisionStatus.PENDING, AGENT, "10:00:00"),
				event(DecisionAction.APPROVE, DecisionStatus.DECIDED, PERSON, "10:30:00"));
		assertThat(WorklogWaits.of(approved, at("11:00:00"))).containsExactly(new WorklogWaiting(7L, span("10:00:00", "10:30:00")));
		List<DecisionEvent> open = List.of(event(DecisionAction.CREATE, DecisionStatus.PENDING, AGENT, "10:00:00"));
		assertThat(WorklogWaits.of(open, at("11:00:00"))).containsExactly(new WorklogWaiting(7L, span("10:00:00", "11:00:00")));
	}

	@Test
	void eventsWithoutAStoredStatusDoNotCount() {
		List<DecisionEvent> log = List.of(
				event(DecisionAction.CREATE, DecisionStatus.PENDING, AGENT, "10:00:00"),
				event(DecisionAction.SYNC, null, AGENT, "10:05:00"),
				event(DecisionAction.APPROVE, DecisionStatus.DECIDED, PERSON, "10:30:00"));
		assertThat(WorklogWaits.of(log, at("11:00:00"))).containsExactly(new WorklogWaiting(7L, span("10:00:00", "10:30:00")));
	}

	@Test
	void aPendingTimeAcrossMidnightIsOneInterval() {
		WorklogSpan overnight = new WorklogSpan(LocalDateTime.parse("2026-06-01T23:50:00"), LocalDateTime.parse("2026-06-02T00:10:00"));
		assertThat(overnight.seconds()).isEqualTo(20 * 60);
	}

	private static List<Long> gapWithWait(List<WorklogSpan> worked, String waitStart, String waitEnd) {
		List<WorklogWaiting> waits = List.of(new WorklogWaiting(1L, span(waitStart, waitEnd)));
		List<WorklogGapPlan> gaps = WorklogTimeline.gapsOf(worked, waits);
		return gaps.isEmpty() ? List.of() : gaps.getFirst().decisionIds();
	}

	private static WorklogSpan span(String start, String end) {
		return new WorklogSpan(at(start), at(end));
	}

	private static LocalDateTime at(String time) {
		return LocalDateTime.parse("2026-06-01T" + time);
	}

	private static DecisionEvent event(DecisionAction action, DecisionStatus status, DecisionActor actor, String time) {
		return DecisionEvent.of(1L, 7L, action, status, actor, at(time));
	}

}
