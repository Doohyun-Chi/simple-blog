package com.simpleblog.component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.simpleblog.entity.WorklogEntry;
import com.simpleblog.entity.WorklogEntryKind;

/**
 * The one calculation of a worklog's timeline, gaps and totals, used by the reads and by the completion. It has no database access: it
 * works on the entries and the waiting times it is given. A gap is a stretch of at least {@link #GAP_SECONDS} between the first start
 * and the last end in which nobody worked.
 */
public final class WorklogTimeline {

	/** The shortest stretch that is a gap; a shorter one is only counted in the stalled time. */
	public static final long GAP_SECONDS = 120;

	private WorklogTimeline() {
	}

	/** The spans of the AGENT and HUMAN entries: the time somebody worked. STALLED entries are not work. */
	public static List<WorklogSpan> workedOf(List<WorklogEntry> entries) {
		return entries.stream()
			.filter((entry) -> entry.kind() != WorklogEntryKind.STALLED)
			.map((entry) -> new WorklogSpan(entry.startedDatetime(), entry.endedDatetime()))
			.toList();
	}

	/** From the first start to the last end of the worked spans; 0 without any. */
	public static long totalSecondsOf(List<WorklogSpan> worked) {
		if (worked.isEmpty()) {
			return 0;
		}
		LocalDateTime first = worked.stream().map(WorklogSpan::start).min(Comparator.naturalOrder()).orElseThrow();
		LocalDateTime last = worked.stream().map(WorklogSpan::end).max(Comparator.naturalOrder()).orElseThrow();
		return new WorklogSpan(first, last).seconds();
	}

	/** The union of the worked spans in seconds: time worked at once counts once. */
	public static long workedSecondsOf(List<WorklogSpan> worked) {
		return union(worked).stream().mapToLong(WorklogSpan::seconds).sum();
	}

	/** The spans sorted by start, with the overlapping and touching ones merged. */
	public static List<WorklogSpan> union(List<WorklogSpan> spans) {
		List<WorklogSpan> merged = new ArrayList<>();
		for (WorklogSpan span : spans.stream().sorted(Comparator.comparing(WorklogSpan::start)).toList()) {
			addMerged(merged, span);
		}
		return merged;
	}

	private static void addMerged(List<WorklogSpan> merged, WorklogSpan span) {
		int last = merged.size() - 1;
		if (last >= 0 && !span.start().isAfter(merged.get(last).end())) {
			WorklogSpan previous = merged.get(last);
			merged.set(last, new WorklogSpan(previous.start(), latest(previous.end(), span.end())));
			return;
		}
		merged.add(span);
	}

	private static LocalDateTime latest(LocalDateTime first, LocalDateTime second) {
		return first.isAfter(second) ? first : second;
	}

	/**
	 * The gaps between the merged worked spans that are at least {@link #GAP_SECONDS} long, in time order, each with the decisions that
	 * were PENDING during it. The stalled time of a worklog counts the shorter gaps too; they are not planned here.
	 */
	public static List<WorklogGapPlan> gapsOf(List<WorklogSpan> worked, List<WorklogWaiting> waits) {
		List<WorklogSpan> merged = union(worked);
		List<WorklogGapPlan> gaps = new ArrayList<>();
		for (int index = 1; index < merged.size(); index++) {
			WorklogSpan gap = new WorklogSpan(merged.get(index - 1).end(), merged.get(index).start());
			if (gap.seconds() >= GAP_SECONDS) {
				gaps.add(new WorklogGapPlan(gap, WorklogWaits.decisionIdsOverlapping(gap, waits)));
			}
		}
		return gaps;
	}

}
