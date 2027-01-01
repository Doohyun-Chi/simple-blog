package com.simpleblog.component;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.simpleblog.dto.WorklogEntryView;
import com.simpleblog.dto.WorklogGapView;
import com.simpleblog.dto.WorklogListView;
import com.simpleblog.dto.WorklogRefView;
import com.simpleblog.dto.WorklogSummaryView;
import com.simpleblog.dto.WorklogTotalsView;
import com.simpleblog.dto.WorklogUsageView;
import com.simpleblog.dto.WorklogView;
import com.simpleblog.entity.Decision;
import com.simpleblog.entity.DecisionIssue;
import com.simpleblog.entity.StallReason;
import com.simpleblog.entity.Worklog;
import com.simpleblog.entity.WorklogEntry;
import com.simpleblog.entity.WorklogRef;
import com.simpleblog.entity.WorklogRefKind;
import com.simpleblog.entity.WorklogStatus;
import com.simpleblog.entity.WorklogUsage;
import com.simpleblog.repository.DecisionIssueRepository;
import com.simpleblog.repository.DecisionRepository;
import com.simpleblog.repository.UserSettingRepository;
import com.simpleblog.repository.WorklogEntryRepository;
import com.simpleblog.repository.WorklogRefRepository;
import com.simpleblog.repository.WorklogUsageRepository;
import org.springframework.stereotype.Component;

/**
 * Builds the worklog answers (be/apispec.yaml). A completed worklog answers its stored totals and has no entries read for the list; only
 * an OPEN worklog has its entries read, for its totals and gaps. No answer carries a session id.
 */
@Component
public class WorklogViews {

	private final WorklogEntryRepository entries;

	private final WorklogUsageRepository usage;

	private final WorklogRefRepository refs;

	private final DecisionRepository decisions;

	private final DecisionIssueRepository issues;

	private final UserSettingRepository settings;

	private final WorklogPlanner planner;

	public WorklogViews(WorklogEntryRepository entries, WorklogUsageRepository usage, WorklogRefRepository refs,
			DecisionRepository decisions, DecisionIssueRepository issues, UserSettingRepository settings, WorklogPlanner planner) {
		this.entries = entries;
		this.usage = usage;
		this.refs = refs;
		this.decisions = decisions;
		this.issues = issues;
		this.settings = settings;
		this.planner = planner;
	}

	/** The entries of a worklog, by start then id. */
	public List<WorklogEntry> entriesOf(Worklog worklog) {
		return this.entries.findByWorklogIdOrderByStartedDatetimeAscIdAsc(worklog.id());
	}

	/** The list of a post: one summary per worklog, newest first. Only the entries of the OPEN worklog are read. */
	public WorklogListView listOf(List<Worklog> worklogs, Map<Long, Long> counts) {
		Map<Long, List<WorklogEntry>> open = new HashMap<>();
		worklogs.stream()
			.filter((worklog) -> worklog.status() == WorklogStatus.OPEN)
			.forEach((worklog) -> open.put(worklog.id(), entriesOf(worklog)));
		Set<Long> userIds = worklogs.stream().map(Worklog::completedUserId).filter(Objects::nonNull).collect(Collectors.toSet());
		Map<Long, String> nicks = nicksOf(userIds);
		return new WorklogListView(worklogs.stream()
			.map((worklog) -> summaryOf(worklog, counts.getOrDefault(worklog.id(), 0L), nicks, open.getOrDefault(worklog.id(), List.of())))
			.toList());
	}

	/** The summary of a worklog. Its totals are stored once completed, and computed from {@code entries} while OPEN. */
	public WorklogSummaryView summaryOf(Worklog worklog, long entryCount, Map<Long, String> nicks, List<WorklogEntry> entries) {
		return new WorklogSummaryView(worklog.id(), worklog.title(), worklog.status(), worklog.createdDatetime(),
				worklog.completedDatetime(), worklog.completedChannel(),
				worklog.completedUserId() == null ? null : nicks.get(worklog.completedUserId()), entryCount,
				totalsOf(worklog, entries));
	}

	/** The totals of a worklog: stored once completed, and from its entries so far while OPEN. */
	public WorklogTotalsView totalsOf(Worklog worklog, List<WorklogEntry> entries) {
		if (worklog.status() == WorklogStatus.COMPLETED) {
			return totalsOf(worklog.totalSeconds(), worklog.workedSeconds());
		}
		List<WorklogSpan> worked = WorklogTimeline.workedOf(entries);
		return totalsOf(WorklogTimeline.totalSecondsOf(worked), WorklogTimeline.workedSecondsOf(worked));
	}

	private static WorklogTotalsView totalsOf(long total, long worked) {
		return new WorklogTotalsView(total, worked, total - worked);
	}

	/** The nick names of the given users, for those who have one. */
	public Map<Long, String> nicksOf(Collection<Long> userIds) {
		Map<Long, String> nicks = new HashMap<>();
		if (!userIds.isEmpty()) {
			this.settings.findAllByUserIdIn(userIds).forEach((setting) -> nicks.put(setting.userId(), setting.nick()));
		}
		return nicks;
	}

	/** The nick names a detail view needs: the completer and the actors of the entries. */
	public Map<Long, String> nicksOfDetail(Worklog worklog, List<WorklogEntry> entries) {
		Set<Long> userIds = Stream.concat(Stream.of(worklog.completedUserId()), entries.stream().map(WorklogEntry::actorId))
			.filter(Objects::nonNull)
			.collect(Collectors.toSet());
		return nicksOf(userIds);
	}

	/**
	 * One worklog with its timeline, agents and gaps. The gaps are planned at {@code now} while OPEN, and none once completed; the
	 * completion plans its own with the same {@link WorklogPlanner}.
	 */
	public WorklogView viewOf(Worklog worklog, List<WorklogEntry> entries, Map<Long, String> nicks, LocalDateTime now) {
		List<WorklogUsage> rows = usageOf(entries);
		Map<Long, List<WorklogRef>> refsByEntry = refsByEntry(entries);
		List<WorklogGapPlan> plans = worklog.status() == WorklogStatus.OPEN
				? this.planner.gapsOf(worklog.postId(), entries, now)
				: List.of();
		Map<Long, DecisionInfo> infos = infosOf(refsByEntry, plans);
		List<WorklogEntryView> entryViews = entries.stream()
			.map((entry) -> entryView(entry, rows, refsByEntry, nicks, infos))
			.toList();
		List<WorklogGapView> gaps = plans.stream().map((plan) -> gapView(plan, infos)).toList();
		return new WorklogView(summaryOf(worklog, entries.size(), nicks, entries), entryViews,
				WorklogAgents.agentsOf(entries, rows), gaps);
	}

	private List<WorklogUsage> usageOf(List<WorklogEntry> entries) {
		if (entries.isEmpty()) {
			return List.of();
		}
		return this.usage.findByIdEntryIdIn(entries.stream().map(WorklogEntry::id).toList());
	}

	private Map<Long, List<WorklogRef>> refsByEntry(List<WorklogEntry> entries) {
		if (entries.isEmpty()) {
			return Map.of();
		}
		return this.refs.findByEntryIdInOrderByIdAsc(entries.stream().map(WorklogEntry::id).toList())
			.stream()
			.collect(Collectors.groupingBy(WorklogRef::entryId));
	}

	private Map<Long, DecisionInfo> infosOf(Map<Long, List<WorklogRef>> refsByEntry, List<WorklogGapPlan> plans) {
		Set<Long> decisionIds = Stream.concat(
				refsByEntry.values().stream().flatMap(List::stream).map(WorklogRef::decisionId),
				plans.stream().flatMap((plan) -> plan.decisionIds().stream()))
			.filter(Objects::nonNull)
			.collect(Collectors.toSet());
		return decisionInfos(decisionIds);
	}

	/** The issue and the question of each decision, so that a reference shows where it is. */
	private Map<Long, DecisionInfo> decisionInfos(Set<Long> decisionIds) {
		if (decisionIds.isEmpty()) {
			return Map.of();
		}
		Map<Long, Long> issueOf = this.decisions.findAllById(decisionIds).stream()
			.collect(Collectors.toMap(Decision::id, Decision::issueId));
		Map<Long, DecisionIssue> issueById = this.issues.findAllById(issueOf.values()).stream()
			.collect(Collectors.toMap(DecisionIssue::id, (issue) -> issue));
		Map<Long, DecisionInfo> infos = new HashMap<>();
		issueOf.forEach((decisionId, issueId) -> {
			DecisionIssue issue = issueById.get(issueId);
			infos.put(decisionId, new DecisionInfo(issueId, issue.number(), issue.question()));
		});
		return infos;
	}

	private WorklogEntryView entryView(WorklogEntry entry, List<WorklogUsage> rows, Map<Long, List<WorklogRef>> refsByEntry,
			Map<Long, String> nicks, Map<Long, DecisionInfo> infos) {
		List<WorklogUsageView> usageViews = WorklogAgents.usageOf(rows.stream()
			.filter((row) -> row.id().entryId().equals(entry.id()))
			.toList());
		List<WorklogRefView> refViews = refsByEntry.getOrDefault(entry.id(), List.of()).stream()
			.map((ref) -> refView(ref, infos))
			.toList();
		return new WorklogEntryView(entry.id(), entry.kind(), entry.stage(), entry.summary(), entry.stallReason(),
				entry.actorId() == null ? null : nicks.get(entry.actorId()), entry.agentName(), entry.startedDatetime(),
				entry.endedDatetime(), WorklogAgents.spanOf(entry).seconds(), entry.activeSeconds(), usageViews, refViews);
	}

	private static WorklogRefView refView(WorklogRef ref, Map<Long, DecisionInfo> infos) {
		if (ref.kind() != WorklogRefKind.DECISION) {
			return new WorklogRefView(ref.kind(), ref.refValue(), null, null, null, null);
		}
		return decisionRef(ref.decisionId(), infos);
	}

	private static WorklogRefView decisionRef(long decisionId, Map<Long, DecisionInfo> infos) {
		DecisionInfo info = infos.get(decisionId);
		return new WorklogRefView(WorklogRefKind.DECISION, null, decisionId, info.issueId(), info.issueNumber(), info.question());
	}

	private static WorklogGapView gapView(WorklogGapPlan plan, Map<Long, DecisionInfo> infos) {
		List<WorklogRefView> refViews = plan.decisionIds().stream()
			.map((decisionId) -> decisionRef(decisionId, infos))
			.toList();
		StallReason reason = plan.waitsForDecision() ? StallReason.DECISION : null;
		return new WorklogGapView(plan.span().start(), plan.span().end(), reason, refViews);
	}

	/** The issue, its number and the question of a decision, as a reference shows them. */
	record DecisionInfo(long issueId, int issueNumber, String question) {
	}

}
