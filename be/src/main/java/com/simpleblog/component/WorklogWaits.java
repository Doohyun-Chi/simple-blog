package com.simpleblog.component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.simpleblog.entity.DecisionEvent;
import com.simpleblog.entity.DecisionStatus;

/**
 * The times decisions waited for a person. A decision waits from its event with the status PENDING until its next event, or until
 * {@code now} when it has none. Events without a stored status do not count at all, neither as a start nor as an end.
 */
public final class WorklogWaits {

	private WorklogWaits() {
	}

	/** The waiting times of the decisions of the events, which are in id order. */
	public static List<WorklogWaiting> of(List<DecisionEvent> events, LocalDateTime now) {
		Map<Long, List<DecisionEvent>> byDecision = events.stream()
			.filter((event) -> event.decisionId() != null && event.status() != null)
			.collect(Collectors.groupingBy(DecisionEvent::decisionId, TreeMap::new, Collectors.toList()));
		List<WorklogWaiting> waits = new ArrayList<>();
		byDecision.forEach((decisionId, log) -> waits.addAll(waitsOf(decisionId, log, now)));
		return waits;
	}

	private static List<WorklogWaiting> waitsOf(long decisionId, List<DecisionEvent> log, LocalDateTime now) {
		List<WorklogWaiting> waits = new ArrayList<>();
		for (int index = 0; index < log.size(); index++) {
			DecisionEvent event = log.get(index);
			if (event.status() == DecisionStatus.PENDING) {
				LocalDateTime end = index + 1 < log.size() ? log.get(index + 1).createdDatetime() : now;
				waits.add(new WorklogWaiting(decisionId, new WorklogSpan(event.createdDatetime(), end)));
			}
		}
		return waits;
	}

	/** The decisions PENDING during a span, sorted and without repeats. */
	static List<Long> decisionIdsOverlapping(WorklogSpan span, List<WorklogWaiting> waits) {
		return waits.stream()
			.filter((wait) -> wait.span().overlaps(span))
			.map(WorklogWaiting::decisionId)
			.distinct()
			.sorted()
			.toList();
	}

}
