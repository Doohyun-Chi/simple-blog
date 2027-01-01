package com.simpleblog.component;

import com.simpleblog.entity.IntegrationType;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostIntegrationKey;
import com.simpleblog.entity.PostType;
import com.simpleblog.exception.DecisionNotFoundException;
import com.simpleblog.repository.DecisionIssueRepository;
import com.simpleblog.repository.DecisionRepository;
import com.simpleblog.repository.PostIntegrationRepository;
import com.simpleblog.repository.WorklogRepository;
import org.springframework.stereotype.Component;

/**
 * Who may read or change the architecture decisions of a post: the requester may change its body, the post is of type POST, and it has
 * the ARCHITECTURE integration. Every refusal is the same {@link DecisionNotFoundException}.
 *
 * <p>The ids of a post, an issue or a decision are read as plain ids before any lock: a post id never changes, so that read is safe. The
 * write path then takes its locks (circles, post, integration row) and reads the rights only after them, in a READ_COMMITTED
 * transaction. A MySQL REPEATABLE READ snapshot would otherwise keep the state read before a wait for the lock.
 */
@Component
public class DecisionAccess {

	private final PostAccess postAccess;

	private final PostIntegrationRepository integrations;

	private final DecisionIssueRepository issues;

	private final DecisionRepository decisions;

	private final WorklogRepository worklogs;

	public DecisionAccess(PostAccess postAccess, PostIntegrationRepository integrations, DecisionIssueRepository issues,
			DecisionRepository decisions, WorklogRepository worklogs) {
		this.postAccess = postAccess;
		this.integrations = integrations;
		this.issues = issues;
		this.decisions = decisions;
		this.worklogs = worklogs;
	}

	/** The id of the post with this slug. */
	public long postIdOfSlug(String slug) {
		return this.postAccess.idOfSlug(slug);
	}

	/** The id of the post of this issue. */
	public long postIdOfIssue(long issueId) {
		return this.issues.postIdOfIssue(issueId).orElseThrow(DecisionNotFoundException::new);
	}

	/** The id of the post of this decision's issue. */
	public long postIdOfDecision(long decisionId) {
		return this.decisions.postIdOfDecision(decisionId).orElseThrow(DecisionNotFoundException::new);
	}

	/** The id of the post of this worklog, read as a plain id before the locks. */
	public long postIdOfWorklog(long worklogId) {
		return this.worklogs.postIdOfWorklog(worklogId).orElseThrow(DecisionNotFoundException::new);
	}

	/** For a read, in a read-only transaction: the post as the requester may see it, with the right to decide on it. */
	public Post readablePost(long postId, long viewerId) {
		Post post = this.postAccess.visibleOfId(postId, viewerId);
		requireRight(post, viewerId);
		if (!this.integrations.existsById(new PostIntegrationKey(postId, IntegrationType.ARCHITECTURE))) {
			throw new DecisionNotFoundException();
		}
		return post;
	}

	/** For a write, in a READ_COMMITTED transaction: the post locked with its circles and its ARCHITECTURE integration, rights read after. */
	public Post lockedWritablePost(long postId, long writerId) {
		Post post = this.postAccess.lockedPostOfId(postId);
		if (this.integrations.lockedOf(postId, IntegrationType.ARCHITECTURE).isEmpty()) {
			throw new DecisionNotFoundException();
		}
		requireRight(post, writerId);
		return post;
	}

	private void requireRight(Post post, long viewerId) {
		if (post.type() != PostType.POST || !this.postAccess.rightsOf(post, viewerId).canEditBody()) {
			throw new DecisionNotFoundException();
		}
	}

}
