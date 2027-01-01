package com.simpleblog.component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.simpleblog.dto.DecisionEventView;
import com.simpleblog.dto.DecisionIssueView;
import com.simpleblog.dto.DecisionSyncView;
import com.simpleblog.dto.DecisionView;
import com.simpleblog.entity.Decision;
import com.simpleblog.entity.DecisionEvent;
import com.simpleblog.entity.DecisionIssue;
import com.simpleblog.repository.DecisionEventRepository;
import com.simpleblog.repository.DecisionRepository;
import com.simpleblog.repository.UserSettingRepository;
import org.springframework.stereotype.Component;

/**
 * Builds the views of issues in a fixed number of queries: one for the decisions, one for the events and one for the nick names,
 * whatever the number of issues. Each view holds its decisions and its events in id order.
 */
@Component
public class DecisionViews {

	private final DecisionRepository decisions;

	private final DecisionEventRepository events;

	private final UserSettingRepository settings;

	public DecisionViews(DecisionRepository decisions, DecisionEventRepository events, UserSettingRepository settings) {
		this.decisions = decisions;
		this.events = events;
		this.settings = settings;
	}

	/** The views of the issues, in the order given. */
	public List<DecisionIssueView> viewsOf(List<DecisionIssue> issues) {
		if (issues.isEmpty()) {
			return List.of();
		}
		List<Long> issueIds = issues.stream().map(DecisionIssue::id).toList();
		List<Decision> rows = this.decisions.findByIssueIdInOrderByIdAsc(issueIds);
		List<DecisionEvent> log = this.events.findByIssueIdInOrderByIdAsc(issueIds);
		Map<Long, String> nicks = nicksOf(issues, rows, log);
		return issues.stream()
			.map((issue) -> issueView(issue, rows, log, nicks))
			.toList();
	}

	public DecisionIssueView viewOf(DecisionIssue issue) {
		return viewsOf(List.of(issue)).getFirst();
	}

	private static DecisionIssueView issueView(DecisionIssue issue, List<Decision> rows, List<DecisionEvent> log,
			Map<Long, String> nicks) {
		List<DecisionView> decisions = rows.stream()
			.filter((row) -> issue.id().equals(row.issueId()))
			.map((row) -> decisionView(row, nicks))
			.toList();
		List<DecisionEventView> events = log.stream()
			.filter((event) -> issue.id().equals(event.issueId()))
			.map((event) -> eventView(event, nicks))
			.toList();
		return new DecisionIssueView(issue.id(), issue.number(), issue.question(), issue.authorKind(),
				nickOf(issue.authorId(), nicks), issue.agentName(), issue.createdDatetime(), decisions, events, syncOf(issue));
	}

	private static DecisionView decisionView(Decision row, Map<Long, String> nicks) {
		return new DecisionView(row.id(), row.content(), row.rationale(), row.contextAnchor(), row.contextVersion(), row.status(),
				row.authorKind(), nickOf(row.authorId(), nicks), row.agentName(), row.createdDatetime());
	}

	private static DecisionEventView eventView(DecisionEvent event, Map<Long, String> nicks) {
		return new DecisionEventView(event.id(), event.decisionId(), event.action(), event.channel(), event.actorKind(),
				nickOf(event.actorId(), nicks), event.agentName(), event.createdDatetime());
	}

	private static DecisionSyncView syncOf(DecisionIssue issue) {
		if (issue.syncedDecisionId() == null) {
			return null;
		}
		return new DecisionSyncView(issue.syncedDecisionId(), issue.syncedAnchor(), issue.syncedVersion(), issue.syncedDatetime());
	}

	private static String nickOf(Long userId, Map<Long, String> nicks) {
		return userId == null ? null : nicks.get(userId);
	}

	private Map<Long, String> nicksOf(List<DecisionIssue> issues, List<Decision> rows, List<DecisionEvent> log) {
		List<Long> userIds = java.util.stream.Stream.of(
				issues.stream().map(DecisionIssue::authorId),
				rows.stream().map(Decision::authorId),
				log.stream().map(DecisionEvent::actorId))
			.flatMap((ids) -> ids)
			.filter(Objects::nonNull)
			.distinct()
			.toList();
		Map<Long, String> nicks = new HashMap<>();
		this.settings.findAllByUserIdIn(userIds)
			.forEach((setting) -> nicks.put(setting.userId(), setting.nick()));
		return nicks;
	}

}
