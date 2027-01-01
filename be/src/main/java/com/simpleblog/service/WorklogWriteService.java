package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.simpleblog.component.DecisionAccess;
import com.simpleblog.component.DecisionDrafts;
import com.simpleblog.component.WorklogGapPlan;
import com.simpleblog.component.WorklogPlanner;
import com.simpleblog.component.WorklogRecordRules;
import com.simpleblog.component.WorklogSpan;
import com.simpleblog.component.WorklogTimeline;
import com.simpleblog.component.WorklogViews;
import com.simpleblog.dto.GapReasonInput;
import com.simpleblog.dto.WorkRecordInput;
import com.simpleblog.dto.WorkRecordedView;
import com.simpleblog.dto.WorkRefInput;
import com.simpleblog.dto.WorkUsageInput;
import com.simpleblog.dto.WorklogOpenedView;
import com.simpleblog.dto.WorklogView;
import com.simpleblog.entity.DecisionActor;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.StallReason;
import com.simpleblog.entity.Worklog;
import com.simpleblog.entity.WorklogEntry;
import com.simpleblog.entity.WorklogEntryKind;
import com.simpleblog.entity.WorklogRef;
import com.simpleblog.entity.WorklogRefKind;
import com.simpleblog.entity.WorklogStatus;
import com.simpleblog.entity.WorklogUsage;
import com.simpleblog.entity.WorkedInterval;
import com.simpleblog.exception.DecisionNotFoundException;
import com.simpleblog.exception.InvalidWorklogException;
import com.simpleblog.exception.WorklogCompletedException;
import com.simpleblog.repository.DecisionRepository;
import com.simpleblog.repository.WorklogEntryRepository;
import com.simpleblog.repository.WorklogRefRepository;
import com.simpleblog.repository.WorklogRepository;
import com.simpleblog.repository.WorklogUsageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Opens, records into and completes the worklogs of a post. Each write takes the post lock first, then the worklog row, and checks the
 * state only after both locks, in READ_COMMITTED, as the decisions do. A refused call changes nothing.
 */
@Service
public class WorklogWriteService {

	public static final int TITLE_MAX = 200;

	public static final int SUMMARY_MAX = 1000;

	private final DecisionAccess access;

	private final WorklogRepository worklogs;

	private final WorklogEntryRepository entries;

	private final WorklogUsageRepository usage;

	private final WorklogRefRepository refs;

	private final DecisionRepository decisions;

	private final WorklogPlanner planner;

	private final WorklogViews views;

	private final Clock clock;

	public WorklogWriteService(DecisionAccess access, WorklogRepository worklogs, WorklogEntryRepository entries,
			WorklogUsageRepository usage, WorklogRefRepository refs, DecisionRepository decisions, WorklogPlanner planner,
			WorklogViews views, Clock clock) {
		this.access = access;
		this.worklogs = worklogs;
		this.entries = entries;
		this.usage = usage;
		this.refs = refs;
		this.decisions = decisions;
		this.planner = planner;
		this.views = views;
		this.clock = clock;
	}

	/** The OPEN worklog of the post, opened with {@code title} when it has none; an existing one keeps its own title. */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public WorklogOpenedView open(long postId, String title, DecisionActor actor) {
		Post post = this.access.lockedWritablePost(postId, actor.userId());
		Optional<Worklog> open = this.worklogs.findFirstByPostIdAndStatusOrderByIdAsc(post.id(), WorklogStatus.OPEN);
		if (open.isPresent()) {
			return new WorklogOpenedView(open.get().id(), open.get().title(), false);
		}
		String name = DecisionDrafts.requiredText(title, "title", TITLE_MAX);
		Worklog saved = this.worklogs.save(Worklog.open(post.id(), post.title(), name, now()));
		return new WorklogOpenedView(saved.id(), saved.title(), true);
	}

	/** Records one interval of work into an OPEN worklog, with its usage and references, in one transaction. */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public WorkRecordedView recordWork(long postId, long worklogId, WorkRecordInput input, DecisionActor actor) {
		this.access.lockedWritablePost(postId, actor.userId());
		Worklog worklog = lockedOf(postId, worklogId);
		requireOpen(worklog);
		LocalDateTime now = now();
		WorklogSpan span = WorklogRecordRules.spanOf(input.start(), input.end(), now);
		WorklogRecordRules.checkKind(input, span);
		WorklogRecordRules.checkRefs(input.refs());
		requireDecisionsOfPost(postId, input.refs());
		return save(worklog, input, span, actor, now);
	}

	private WorkRecordedView save(Worklog worklog, WorkRecordInput input, WorklogSpan span, DecisionActor actor, LocalDateTime now) {
		String summary = DecisionDrafts.requiredText(input.summary(), "summary", SUMMARY_MAX);
		String agentName = DecisionDrafts.requiredText(input.agentName(), "agentName", DecisionDrafts.AGENT_MAX);
		if (input.kind() == WorklogEntryKind.AGENT) {
			requireNoOverlap(worklog.id(), input, span);
		}
		WorkedInterval work = new WorkedInterval(input.stage(), summary, agentName, span.start(), span.end());
		WorklogEntry entry = input.kind() == WorklogEntryKind.AGENT
				? WorklogEntry.agent(worklog.id(), work, actor.userId(), input.sessionId(), input.activeSeconds(), now)
				: WorklogEntry.human(worklog.id(), recordedBy(work, actor), actor.userId(), now);
		WorklogEntry saved = this.entries.save(entry);
		saveUsage(saved.id(), input.usage());
		saveRefs(saved.id(), input.refs());
		return new WorkRecordedView(worklog.id(), saved.id());
	}

	/** A HUMAN entry is recorded by the agent of the key: the name of the recording agent, not the one given. */
	private static WorkedInterval recordedBy(WorkedInterval work, DecisionActor actor) {
		return new WorkedInterval(work.stage(), work.summary(), actor.agentName(), work.start(), work.end());
	}

	private void requireNoOverlap(long worklogId, WorkRecordInput input, WorklogSpan span) {
		if (this.entries.existsAgentOverlapping(worklogId, input.sessionId(), span.start(), span.end())) {
			throw new InvalidWorklogException("an AGENT entry of this session overlaps the interval");
		}
	}

	private void saveUsage(long entryId, List<WorkUsageInput> rows) {
		if (rows == null) {
			return;
		}
		for (WorkUsageInput row : rows) {
			this.usage.save(WorklogUsage.of(entryId, DecisionDrafts.requiredText(row.model(), "model", 100), row.callCount(),
					row.outputTokens(), row.cacheReadTokens(), row.cacheWriteTokens(), row.uncachedInputTokens()));
		}
	}

	private void saveRefs(long entryId, List<WorkRefInput> rows) {
		if (rows == null) {
			return;
		}
		rows.forEach((row) -> this.refs.save(WorklogRef.of(entryId, row.kind(), row.value(), row.decisionId())));
	}

	/** A DECISION reference names a decision of this post; any other decision is refused. */
	private void requireDecisionsOfPost(long postId, List<WorkRefInput> rows) {
		if (rows == null) {
			return;
		}
		for (WorkRefInput row : rows) {
			if (row.kind() == WorklogRefKind.DECISION && this.decisions.postIdOfDecision(row.decisionId()).orElse(-1L) != postId) {
				throw new InvalidWorklogException("a DECISION reference must name a decision of the post");
			}
		}
	}

	/**
	 * Completes an OPEN worklog: the STALLED entries of the gaps are made with their reasons, and the totals are stored. A gap in which a
	 * decision was PENDING is DECISION whatever reason is given; the other gaps take their reason from {@code reasons}, if any.
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public WorklogView complete(long postId, long worklogId, DecisionActor actor, List<GapReasonInput> reasons) {
		this.access.lockedWritablePost(postId, actor.userId());
		Worklog worklog = lockedOf(postId, worklogId);
		List<WorklogEntry> existing = this.views.entriesOf(worklog);
		if (worklog.status() == WorklogStatus.COMPLETED) {
			throw new WorklogCompletedException(this.views.viewOf(worklog, existing, this.views.nicksOfDetail(worklog, existing), now()));
		}
		LocalDateTime now = now();
		List<WorklogGapPlan> gaps = this.planner.gapsOf(postId, existing, now);
		Map<WorklogSpan, StallReason> given = reasonsOf(gaps, reasons == null ? List.of() : reasons);
		for (WorklogGapPlan gap : gaps) {
			writeStalled(worklog.id(), gap, gap.waitsForDecision() ? StallReason.DECISION : given.get(gap.span()), now);
		}
		List<WorklogSpan> worked = WorklogTimeline.workedOf(existing);
		worklog.complete(actor.userId(), actor.channel(), now, WorklogTimeline.totalSecondsOf(worked),
				WorklogTimeline.workedSecondsOf(worked));
		List<WorklogEntry> all = this.views.entriesOf(worklog);
		return this.views.viewOf(worklog, all, this.views.nicksOfDetail(worklog, all), now);
	}

	private void writeStalled(long worklogId, WorklogGapPlan gap, StallReason reason, LocalDateTime now) {
		WorklogEntry stalled = this.entries.save(WorklogEntry.stalled(worklogId, gap.span().start(), gap.span().end(), reason, now));
		gap.decisionIds().forEach((decisionId) -> this.refs.save(WorklogRef.of(stalled.id(), WorklogRefKind.DECISION, null, decisionId)));
	}

	/** The reasons the agent gave, each matched to a gap by its start and end; one that matches no gap, or a second for a gap, is refused. */
	private static Map<WorklogSpan, StallReason> reasonsOf(List<WorklogGapPlan> gaps, List<GapReasonInput> reasons) {
		Map<WorklogSpan, StallReason> given = new HashMap<>();
		for (GapReasonInput reason : reasons) {
			WorklogSpan span = new WorklogSpan(reason.start(), reason.end());
			if (gaps.stream().noneMatch((gap) -> gap.span().equals(span))) {
				throw new InvalidWorklogException("a gap reason matches no gap of the worklog");
			}
			if (given.put(span, reason.reason()) != null) {
				throw new InvalidWorklogException("a gap has two reasons");
			}
		}
		return given;
	}

	private Worklog lockedOf(long postId, long worklogId) {
		Worklog worklog = this.worklogs.lockedById(worklogId).orElseThrow(DecisionNotFoundException::new);
		if (!worklog.postId().equals(postId)) {
			throw new DecisionNotFoundException();
		}
		return worklog;
	}

	private static void requireOpen(Worklog worklog) {
		if (worklog.status() != WorklogStatus.OPEN) {
			throw new InvalidWorklogException(WorklogCompletedException.MESSAGE);
		}
	}

	private LocalDateTime now() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
