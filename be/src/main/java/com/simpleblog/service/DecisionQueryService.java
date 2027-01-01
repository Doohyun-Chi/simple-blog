package com.simpleblog.service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

import com.simpleblog.component.DecisionAccess;
import com.simpleblog.component.DecisionViews;
import com.simpleblog.component.LiveDecisions;
import com.simpleblog.dto.DecisionIssueListView;
import com.simpleblog.dto.DecisionIssueSummaryListView;
import com.simpleblog.dto.DecisionIssueSummaryView;
import com.simpleblog.dto.DecisionIssueView;
import com.simpleblog.dto.DecisionSummaryView;
import com.simpleblog.dto.DecisionView;
import com.simpleblog.dto.IntegrationActivityView;
import com.simpleblog.dto.McpDecisionEventListView;
import com.simpleblog.dto.McpDecisionEventView;
import com.simpleblog.entity.AuthorKind;
import com.simpleblog.entity.DecisionEvent;
import com.simpleblog.entity.DecisionIssue;
import com.simpleblog.entity.DecisionStatus;
import com.simpleblog.entity.Post;
import com.simpleblog.exception.DecisionNotFoundException;
import com.simpleblog.exception.InvalidDecisionException;
import com.simpleblog.repository.DecisionEventRepository;
import com.simpleblog.repository.DecisionIssueRepository;
import com.simpleblog.repository.DecisionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The reads of the decisions of a post. A list is read in one read-only transaction: its issues and its {@code lastEventId} come from one
 * snapshot, as the contract requires, so polling with {@code after} = {@code lastEventId} misses no event.
 */
@Service
public class DecisionQueryService {

	private final DecisionAccess access;

	private final DecisionIssueRepository issues;

	private final DecisionRepository decisions;

	private final DecisionEventRepository events;

	private final DecisionViews views;

	public DecisionQueryService(DecisionAccess access, DecisionIssueRepository issues, DecisionRepository decisions,
			DecisionEventRepository events, DecisionViews views) {
		this.access = access;
		this.issues = issues;
		this.decisions = decisions;
		this.events = events;
		this.views = views;
	}

	/**
	 * The issues of the post in three groups: those with a PENDING decision, then those an agent raised with no decision yet, then all
	 * others; each group by id. With {@code after}, only the whole issues that have an event above it.
	 */
	@Transactional(readOnly = true)
	public DecisionIssueListView listOf(long postId, long viewerId, long after) {
		Post post = this.access.readablePost(postId, viewerId);
		long lastEventId = this.events.lastIdOfPost(post.id());
		List<DecisionIssueView> ordered = this.views.viewsOf(this.issues.findByPostIdOrderByIdAsc(post.id())).stream()
			.filter((issue) -> hasEventAfter(issue, after))
			.sorted(Comparator.comparingInt(DecisionQueryService::groupOf))
			.toList();
		return new DecisionIssueListView(ordered, lastEventId);
	}

	@Transactional(readOnly = true)
	public DecisionIssueView issueOf(long postId, long viewerId, long issueId) {
		Post post = this.access.readablePost(postId, viewerId);
		DecisionIssue issue = this.issues.findByIdAndPostId(issueId, post.id()).orElseThrow(DecisionNotFoundException::new);
		return this.views.viewOf(issue);
	}

	/** The count of what waits in the integration: the PENDING decisions. For the author only. */
	@Transactional(readOnly = true)
	public IntegrationActivityView activityOf(long postId, long viewerId) {
		Post post = this.access.readablePost(postId, viewerId);
		if (!Long.valueOf(viewerId).equals(post.authorId())) {
			throw new DecisionNotFoundException();
		}
		return new IntegrationActivityView(this.decisions.countPendingOfPost(post.id()));
	}

	/** The MCP list: one summary per issue, with its live decision; {@code filter} is all, pending or unsynced. */
	@Transactional(readOnly = true)
	public DecisionIssueSummaryListView summariesOf(long postId, long viewerId, String filter) {
		Post post = this.access.readablePost(postId, viewerId);
		List<DecisionIssueSummaryView> summaries = this.views.viewsOf(this.issues.findByPostIdOrderByIdAsc(post.id())).stream()
			.map(DecisionQueryService::summaryOf)
			.filter(matcherOf(filter))
			.toList();
		return new DecisionIssueSummaryListView(summaries);
	}

	/** The events of the post above {@code after}, in id order, with the current status of their decisions, and the last event id. */
	@Transactional(readOnly = true)
	public McpDecisionEventListView eventsOf(long postId, long viewerId, long after) {
		Post post = this.access.readablePost(postId, viewerId);
		long lastEventId = this.events.lastIdOfPost(post.id());
		List<DecisionEvent> log = this.events.listAfterOfPost(post.id(), after);
		Map<Long, DecisionStatus> statuses = statusesOf(log);
		List<McpDecisionEventView> list = log.stream()
			.map((event) -> new McpDecisionEventView(event.id(), event.issueId(), event.decisionId(), event.action(), event.channel(),
					statuses.get(event.decisionId())))
			.toList();
		return new McpDecisionEventListView(list, lastEventId);
	}

	private Map<Long, DecisionStatus> statusesOf(List<DecisionEvent> log) {
		List<Long> ids = log.stream().map(DecisionEvent::decisionId).filter(Objects::nonNull).distinct().toList();
		Map<Long, DecisionStatus> statuses = new HashMap<>();
		if (!ids.isEmpty()) {
			this.decisions.findByIdIn(ids).forEach((row) -> statuses.put(row.id(), row.status()));
		}
		return statuses;
	}

	private static boolean hasEventAfter(DecisionIssueView issue, long after) {
		return issue.events().stream().anyMatch((event) -> event.id() > after);
	}

	/** 0 for an issue with a PENDING decision, 1 for an agent's issue with only opinions, 2 for every other. */
	private static int groupOf(DecisionIssueView issue) {
		if (issue.decisions().stream().anyMatch((row) -> row.status() == DecisionStatus.PENDING)) {
			return 0;
		}
		boolean onlyOpinions = issue.decisions().stream().allMatch((row) -> row.status() == DecisionStatus.OPINION);
		return issue.authorKind() == AuthorKind.AGENT && onlyOpinions ? 1 : 2;
	}

	private static DecisionIssueSummaryView summaryOf(DecisionIssueView issue) {
		DecisionSummaryView live = LiveDecisions.of(issue.decisions(), DecisionView::status)
			.map((row) -> new DecisionSummaryView(row.id(), row.content(), row.status()))
			.orElse(null);
		return new DecisionIssueSummaryView(issue.id(), issue.question(), live, issue.synced());
	}

	private static Predicate<DecisionIssueSummaryView> matcherOf(String filter) {
		String name = filter == null ? "all" : filter;
		return switch (name) {
			case "all" -> (summary) -> true;
			case "pending" -> (summary) -> summary.decision() != null && summary.decision().status() == DecisionStatus.PENDING;
			case "unsynced" -> (summary) -> summary.synced() == null;
			default -> throw new InvalidDecisionException("filter must be all, pending or unsynced");
		};
	}

}
