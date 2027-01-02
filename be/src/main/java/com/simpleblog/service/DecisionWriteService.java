package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Function;

import com.simpleblog.component.DecisionAccess;
import com.simpleblog.component.DecisionDrafts;
import com.simpleblog.component.DecisionViews;
import com.simpleblog.component.LiveDecisions;
import com.simpleblog.dto.DecisionReplacementInput;
import com.simpleblog.dto.DecisionWriteView;
import com.simpleblog.dto.ChangeActor;
import com.simpleblog.dto.ChangeEvent;
import com.simpleblog.dto.ChangeEvent.DecisionChange;
import com.simpleblog.entity.AuthorKind;
import com.simpleblog.entity.Decision;
import com.simpleblog.entity.DecisionAction;
import com.simpleblog.entity.DecisionActor;
import com.simpleblog.entity.DecisionDraft;
import com.simpleblog.entity.DecisionEvent;
import com.simpleblog.entity.DecisionIssue;
import com.simpleblog.entity.DecisionStatus;
import com.simpleblog.entity.Post;
import com.simpleblog.exception.DecisionConflictException;
import com.simpleblog.exception.DecisionNotFoundException;
import com.simpleblog.exception.InvalidDecisionException;
import com.simpleblog.repository.DecisionEventRepository;
import com.simpleblog.repository.DecisionIssueRepository;
import com.simpleblog.repository.DecisionRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every change of the decisions of a post, each in one transaction. The transaction runs at READ_COMMITTED on purpose: MySQL's default
 * REPEATABLE READ fixes the snapshot at the first plain read, so after a wait for the lock a read could show the state from before the
 * other change committed, and two answers could both pass the check. Here the post is found by its id only, locked with its circles and
 * its integration, and only then are the rights, the issue and the decisions read, so each read sees what is committed. The draft
 * functions are applied after the lock too, because they read the post's current version. Isolation is not applied when a transaction
 * is already open, as in the tests that roll back around the call.
 */
@Service
public class DecisionWriteService {

	private static final int QUESTION_MAX = 1000;

	private final DecisionAccess access;

	private final DecisionIssueRepository issues;

	private final DecisionRepository decisions;

	private final DecisionEventRepository events;

	private final DecisionViews views;

	private final Clock clock;

	private final ApplicationEventPublisher publisher;

	public DecisionWriteService(DecisionAccess access, DecisionIssueRepository issues, DecisionRepository decisions,
			DecisionEventRepository events, DecisionViews views, Clock clock, ApplicationEventPublisher publisher) {
		this.access = access;
		this.issues = issues;
		this.decisions = decisions;
		this.events = events;
		this.views = views;
		this.publisher = publisher;
		this.clock = clock;
	}

	/** Raises a question on the post with no decision: a CREATE event with no decision. */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public DecisionWriteView raise(long postId, String question, DecisionActor actor) {
		Post post = this.access.lockedWritablePost(postId, actor.userId());
		String text = DecisionDrafts.requiredText(question, "question", QUESTION_MAX);
		int number = this.issues.highestNumberOf(post.id()) + 1;
		DecisionIssue issue = this.issues.save(DecisionIssue.raise(post.id(), number, post.title(), text, actor, now()));
		DecisionEvent event = this.events.save(DecisionEvent.of(issue.id(), null, DecisionAction.CREATE, null, actor, now()));
		if (actor.kind() == AuthorKind.USER) {
			announce(post, issue.id(), null, DecisionChange.ISSUE_RAISED, actor);
		}
		return new DecisionWriteView(issue.id(), issue.number(), null, null, event.id());
	}

	/**
	 * Adds a decision or an opinion to an issue. A decision other than an opinion is refused while the issue has a live one; the draft
	 * is built after the lock.
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public DecisionWriteView addDecision(long postId, long issueId, Function<Post, DecisionDraft> draft, DecisionActor actor) {
		Post post = this.access.lockedWritablePost(postId, actor.userId());
		DecisionIssue issue = issueOf(issueId, post);
		DecisionDraft row = draft.apply(post);
		List<Decision> rows = this.decisions.findByIssueIdInOrderByIdAsc(List.of(issueId));
		if (row.status() != DecisionStatus.OPINION) {
			requireNoLive(issue, rows);
		}
		Decision saved = this.decisions.save(Decision.of(issueId, row, actor, now()));
		DecisionEvent event = this.events.save(DecisionEvent.of(issueId, saved.id(), DecisionAction.CREATE, saved.status(), actor, now()));
		announceAdded(post, issueId, saved, actor);
		return new DecisionWriteView(issueId, issue.number(), saved.id(), saved.status(), event.id());
	}

	/** Changes the status of a decision of the issue, checked against the status the requester saw. */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public DecisionWriteView changeStatus(long postId, long issueId, long decisionId, StatusChange change, DecisionActor actor) {
		Post post = this.access.lockedWritablePost(postId, actor.userId());
		DecisionIssue issue = issueOf(issueId, post);
		Decision row = this.decisions.findByIdAndIssueId(decisionId, issueId).orElseThrow(DecisionNotFoundException::new);
		return move(post, issue, row, change, actor);
	}

	/** Records that a DECIDED decision was carried out: it becomes APPLIED, with an APPLY event. */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public DecisionWriteView apply(long postId, long decisionId, DecisionActor actor) {
		Post post = this.access.lockedWritablePost(postId, actor.userId());
		Decision row = this.decisions.findById(decisionId).orElseThrow(DecisionNotFoundException::new);
		DecisionIssue issue = issueOf(row.issueId(), post);
		return move(post, issue, row, new StatusChange(DecisionStatus.DECIDED, DecisionStatus.APPLIED, null), actor);
	}

	/**
	 * Records where the document holds the decision: an APPLIED decision with its section and the version of the post. With none of the
	 * three, a revoked record is cleared, when no decision of the issue is APPLIED. A SYNC event is recorded in either case.
	 */
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public DecisionWriteView sync(long postId, long issueId, SyncInput input, DecisionActor actor) {
		Post post = this.access.lockedWritablePost(postId, actor.userId());
		DecisionIssue issue = issueOf(issueId, post);
		List<Decision> rows = this.decisions.findByIssueIdInOrderByIdAsc(List.of(issueId));
		if (input.allAbsent()) {
			return clear(issue, rows, actor);
		}
		return recordSync(post, issue, rows, input, actor);
	}

	private DecisionWriteView recordSync(Post post, DecisionIssue issue, List<Decision> rows, SyncInput input, DecisionActor actor) {
		if (input.decisionId() == null || input.anchor() == null || input.version() == null) {
			throw new InvalidDecisionException("decisionId, anchor and version are given together or not at all");
		}
		Decision row = rowOf(rows, input.decisionId());
		if (row.status() != DecisionStatus.APPLIED) {
			throw new InvalidDecisionException("only an APPLIED decision is written into the document");
		}
		if (input.version() < 0 || input.version() > post.version()) {
			throw new InvalidDecisionException("version must be a version of the post that is not above its current one");
		}
		String anchor = DecisionDrafts.requiredText(input.anchor(), "anchor", DecisionDrafts.ANCHOR_MAX);
		issue.sync(row.id(), anchor, input.version(), now());
		long eventId = syncEvent(issue, row, actor);
		return new DecisionWriteView(issue.id(), issue.number(), row.id(), row.status(), eventId);
	}

	/** Moves a row to the status of the change, and writes its event and, for a replacement, the new DECIDED decision. */
	private DecisionWriteView move(Post post, DecisionIssue issue, Decision row, StatusChange change, DecisionActor actor) {
		requireMovable(issue, row, change);
		DecisionStatus next = row.status().moveTo(change.target())
			.orElseThrow(() -> new InvalidDecisionException("the decision cannot move to " + change.target()));
		row.moveTo(next);
		DecisionEvent event = this.events.save(DecisionEvent.of(issue.id(), row.id(), DecisionAction.movingTo(next), next, actor, now()));
		announceMoved(post, issue.id(), row.id(), next, actor);
		if (change.replacement() != null) {
			return addReplacement(post, issue, change.replacement(), actor);
		}
		return new DecisionWriteView(issue.id(), issue.number(), row.id(), next, event.id());
	}

	/** The replacement answers with the new decision and the CREATE event that follows the revocation, as the contract says. */
	private DecisionWriteView addReplacement(Post post, DecisionIssue issue, Function<Post, DecisionDraft> replacement,
			DecisionActor actor) {
		requireNoLive(issue, this.decisions.findByIssueIdInOrderByIdAsc(List.of(issue.id())));
		Decision fresh = this.decisions.save(Decision.of(issue.id(), replacement.apply(post), actor, now()));
		DecisionEvent event = this.events.save(DecisionEvent.of(issue.id(), fresh.id(), DecisionAction.CREATE, fresh.status(), actor, now()));
		return new DecisionWriteView(issue.id(), issue.number(), fresh.id(), fresh.status(), event.id());
	}

	/** Clears the record of a revoked decision; the answer has no decision and no status, the event keeps the revoked decision's id. */
	private DecisionWriteView clear(DecisionIssue issue, List<Decision> rows, DecisionActor actor) {
		if (issue.syncedDecisionId() == null) {
			throw new InvalidDecisionException("nothing is recorded as written into the document");
		}
		Decision synced = rowOf(rows, issue.syncedDecisionId());
		if (synced.status() != DecisionStatus.REVOKED) {
			throw new InvalidDecisionException("only the record of a revoked decision is cleared");
		}
		if (rows.stream().anyMatch((row) -> row.status() == DecisionStatus.APPLIED)) {
			throw new InvalidDecisionException("an APPLIED decision of the issue is still in the document");
		}
		issue.clearSync();
		return new DecisionWriteView(issue.id(), issue.number(), null, null, syncEvent(issue, synced, actor));
	}

	/** The SYNC event, about the written decision, which keeps its status: a SYNC changes no status. */
	private long syncEvent(DecisionIssue issue, Decision row, DecisionActor actor) {
		return this.events.save(DecisionEvent.of(issue.id(), row.id(), DecisionAction.SYNC, row.status(), actor, now())).id();
	}

	private static Decision rowOf(List<Decision> rows, long decisionId) {
		return rows.stream().filter((row) -> row.id().equals(decisionId)).findFirst().orElseThrow(DecisionNotFoundException::new);
	}

	/** The rules of a change, checked before the status: a 400 for a request that breaks a rule, a 409 for a state that differs. */
	private void requireMovable(DecisionIssue issue, Decision row, StatusChange change) {
		if (change.target() == DecisionStatus.DECIDED && change.currentStatus() != DecisionStatus.PENDING) {
			throw new InvalidDecisionException("a decision is approved only from PENDING");
		}
		if (change.replacement() != null && change.target() != DecisionStatus.REVOKED) {
			throw new InvalidDecisionException("a replacement goes with a revocation only");
		}
		if (row.status() == DecisionStatus.OPINION) {
			throw conflict("An opinion has no status to change.", issue);
		}
		if (row.status() != change.currentStatus()) {
			throw conflict("The decision is " + row.status() + " now; read the issue again.", issue);
		}
	}

	private void requireNoLive(DecisionIssue issue, List<Decision> rows) {
		LiveDecisions.of(rows, Decision::status).ifPresent((live) -> {
			throw conflict("The issue has a live decision, " + live.status() + ", now; read the issue again.", issue);
		});
	}

	private DecisionConflictException conflict(String message, DecisionIssue issue) {
		return new DecisionConflictException(message, this.views.viewOf(issue));
	}

	private DecisionIssue issueOf(long issueId, Post post) {
		return this.issues.findByIdAndPostId(issueId, post.id()).orElseThrow(DecisionNotFoundException::new);
	}

	private LocalDateTime now() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

	/** A status change: the status the requester saw, the target, and for a revocation the draft of the replacement, or null. */
	public record StatusChange(DecisionStatus currentStatus, DecisionStatus target, Function<Post, DecisionDraft> replacement) {

		/** A change checked from the status the requester saw; a replacement is built from its text once the post is locked. */
		public static StatusChange of(String current, String target, DecisionReplacementInput replacement) {
			DecisionStatus currentStatus = DecisionDrafts.statusOf(current, DecisionStatus.PENDING, DecisionStatus.DECIDED,
					DecisionStatus.APPLIED);
			DecisionStatus targetStatus = DecisionDrafts.statusOf(target, DecisionStatus.DECIDED, DecisionStatus.REVOKED);
			Function<Post, DecisionDraft> draft = replacement == null ? null : (post) -> DecisionDrafts.replacement(replacement, post);
			return new StatusChange(currentStatus, targetStatus, draft);
		}

	}

	/** A sync: the decision, the section it was written into and the version of the post; all three absent clears the record. */
	public record SyncInput(Long decisionId, String anchor, Long version) {

		boolean allAbsent() {
			return this.decisionId == null && this.anchor == null && this.version == null;
		}

	}

	/** Tells the notifications of a change of a decision or an issue, made by {@code actor}. */
	private void announce(Post post, long issueId, Long decisionId, DecisionChange change, DecisionActor actor) {
		this.publisher.publishEvent(new ChangeEvent.DecisionChanged(post.id(), issueId, decisionId, change,
				new ChangeActor(actor.userId(), actor.kind())));
	}

	/** A PENDING decision alerts its post's author; an opinion does too, when a person wrote it. A DECIDED one is not announced. */
	private void announceAdded(Post post, long issueId, Decision saved, DecisionActor actor) {
		if (saved.status() == DecisionStatus.PENDING) {
			announce(post, issueId, saved.id(), DecisionChange.PENDING_ADDED, actor);
		}
		else if (saved.status() == DecisionStatus.OPINION && actor.kind() == AuthorKind.USER) {
			announce(post, issueId, saved.id(), DecisionChange.OPINION_ADDED, actor);
		}
	}

	/** An approval to DECIDED or a revocation to REVOKED alerts the author of the decision; the replacement after a revocation does not. */
	private void announceMoved(Post post, long issueId, long decisionId, DecisionStatus next, DecisionActor actor) {
		if (next == DecisionStatus.DECIDED) {
			announce(post, issueId, decisionId, DecisionChange.APPROVED, actor);
		}
		else if (next == DecisionStatus.REVOKED) {
			announce(post, issueId, decisionId, DecisionChange.REVOKED, actor);
		}
	}

}
