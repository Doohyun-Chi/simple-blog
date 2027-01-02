package com.simpleblog.service;

import java.util.List;

import com.simpleblog.component.CirclePostViewers;
import com.simpleblog.component.NotificationMessages;
import com.simpleblog.dto.ChangeEvent.DecisionChange;
import com.simpleblog.dto.ChangeEvent.DecisionChanged;
import com.simpleblog.entity.Decision;
import com.simpleblog.entity.NotificationTitle;
import com.simpleblog.entity.Post;
import com.simpleblog.repository.DecisionRepository;
import com.simpleblog.repository.PostRepository;
import org.springframework.stereotype.Service;

/**
 * Processes a change of a decision or an issue (architecture-for-notification, Event Generation). A raised issue, an opinion and a
 * pending decision go to the post's author; an approval or a revocation goes to the author of the decision, which for an agent is the
 * owner of its key. Which changes are published at all is decided where they are made.
 */
@Service
public class DecisionChangedProcessor implements ChangeProcessor<DecisionChanged> {

	private final PostRepository posts;

	private final DecisionRepository decisions;

	private final CirclePostViewers viewers;

	private final NotificationWriter writer;

	private final NotificationMessages messages;

	public DecisionChangedProcessor(PostRepository posts, DecisionRepository decisions, CirclePostViewers viewers,
			NotificationWriter writer, NotificationMessages messages) {
		this.posts = posts;
		this.decisions = decisions;
		this.viewers = viewers;
		this.writer = writer;
		this.messages = messages;
	}

	@Override
	public Class<DecisionChanged> eventType() {
		return DecisionChanged.class;
	}

	@Override
	public void process(DecisionChanged event) {
		Post post = this.posts.findById(event.postId()).orElse(null);
		if (post == null) {
			return;
		}
		Long recipient = recipientOf(event, post);
		if (recipient == null || event.actor().isPersonOf(recipient) || !this.viewers.readableBy(post, recipient)) {
			return;
		}
		Sort sort = sortOf(event.change());
		this.writer.publish(recipient, post.id(), event.actor(), sort.title(),
				this.messages.decisionChanged(event.actor(), post, sort.action()));
	}

	/** The author of the post for an issue, an opinion or a pending decision; the author of the decision for an approval or a revocation. */
	private Long recipientOf(DecisionChanged event, Post post) {
		if (event.change() == DecisionChange.APPROVED || event.change() == DecisionChange.REVOKED) {
			return decisionAuthorOf(event.decisionId());
		}
		return post.authorId();
	}

	private Long decisionAuthorOf(Long decisionId) {
		if (decisionId == null) {
			return null;
		}
		List<Decision> found = this.decisions.findByIdIn(List.of(decisionId));
		return found.isEmpty() ? null : found.get(0).authorId();
	}

	private static Sort sortOf(DecisionChange change) {
		return switch (change) {
			case ISSUE_RAISED -> new Sort(NotificationTitle.ISSUE_RAISED, "이슈를 올렸습니다");
			case OPINION_ADDED -> new Sort(NotificationTitle.OPINION_ADDED, "의견을 올렸습니다");
			case PENDING_ADDED -> new Sort(NotificationTitle.DECISION_PENDING, "승인이 필요한 결정을 올렸습니다");
			case APPROVED -> new Sort(NotificationTitle.DECISION_APPROVED, "결정을 승인했습니다");
			case REVOKED -> new Sort(NotificationTitle.DECISION_REVOKED, "결정을 철회했습니다");
		};
	}

	/** The title of a sort of decision alert and the sentence of its message. */
	private record Sort(NotificationTitle title, String action) {
	}

}
