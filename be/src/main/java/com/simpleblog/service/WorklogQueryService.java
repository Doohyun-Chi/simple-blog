package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.simpleblog.component.DecisionAccess;
import com.simpleblog.component.WorklogViews;
import com.simpleblog.dto.WorklogEntryCount;
import com.simpleblog.dto.WorklogListView;
import com.simpleblog.dto.WorklogView;
import com.simpleblog.entity.Worklog;
import com.simpleblog.entity.WorklogEntry;
import com.simpleblog.entity.WorklogStatus;
import com.simpleblog.exception.DecisionNotFoundException;
import com.simpleblog.repository.WorklogEntryRepository;
import com.simpleblog.repository.WorklogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads the worklogs of a post for the screen and for the MCP tools, with the rights of the decisions. */
@Service
public class WorklogQueryService {

	private final DecisionAccess access;

	private final WorklogRepository worklogs;

	private final WorklogEntryRepository entries;

	private final WorklogViews views;

	private final Clock clock;

	public WorklogQueryService(DecisionAccess access, WorklogRepository worklogs, WorklogEntryRepository entries, WorklogViews views,
			Clock clock) {
		this.access = access;
		this.worklogs = worklogs;
		this.entries = entries;
		this.views = views;
		this.clock = clock;
	}

	/** The worklogs of the post, newest first. */
	@Transactional(readOnly = true)
	public WorklogListView listOf(long postId, long viewerId) {
		this.access.readablePost(postId, viewerId);
		List<Worklog> list = this.worklogs.findByPostIdOrderByCreatedDatetimeDescIdDesc(postId);
		Map<Long, Long> counts = this.entries.countsOfPost(postId).stream()
			.collect(Collectors.toMap(WorklogEntryCount::worklogId, WorklogEntryCount::count));
		return this.views.listOf(list, counts);
	}

	/** One worklog of the post, with its timeline; another post's worklog is answered as not found. */
	@Transactional(readOnly = true)
	public WorklogView readOf(long postId, long viewerId, long worklogId) {
		this.access.readablePost(postId, viewerId);
		Worklog worklog = this.worklogs.findById(worklogId)
			.filter((found) -> found.postId().equals(postId))
			.orElseThrow(DecisionNotFoundException::new);
		List<WorklogEntry> list = this.views.entriesOf(worklog);
		return this.views.viewOf(worklog, list, this.views.nicksOfDetail(worklog, list), now());
	}

	/** The number of OPEN worklogs of the post: 1 or 0. The caller has already checked the rights. */
	@Transactional(readOnly = true)
	public long openCountOf(long postId) {
		return this.worklogs.countByPostIdAndStatus(postId, WorklogStatus.OPEN);
	}

	private LocalDateTime now() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
