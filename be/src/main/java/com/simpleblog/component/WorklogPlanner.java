package com.simpleblog.component;

import java.time.LocalDateTime;
import java.util.List;

import com.simpleblog.entity.WorklogEntry;
import com.simpleblog.repository.DecisionEventRepository;
import org.springframework.stereotype.Component;

/**
 * The gaps of a worklog, computed the same way by the reads and by the completion: from its entries and the waiting times of the post's
 * decisions, with {@code now} as the end of a decision that still waits.
 */
@Component
public class WorklogPlanner {

	private final DecisionEventRepository events;

	public WorklogPlanner(DecisionEventRepository events) {
		this.events = events;
	}

	/** The gaps between the work of the entries, in time order, each with the decisions that were PENDING during it. */
	public List<WorklogGapPlan> gapsOf(long postId, List<WorklogEntry> entries, LocalDateTime now) {
		List<WorklogSpan> worked = WorklogTimeline.workedOf(entries);
		if (worked.size() < 2) {
			return List.of();
		}
		List<WorklogWaiting> waits = WorklogWaits.of(this.events.listStatusedOfPost(postId), now);
		return WorklogTimeline.gapsOf(worked, waits);
	}

}
