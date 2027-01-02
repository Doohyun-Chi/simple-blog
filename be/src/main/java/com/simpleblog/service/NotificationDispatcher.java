package com.simpleblog.service;

import com.simpleblog.config.AsyncConfig;
import com.simpleblog.dto.ChangeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Takes a change after its transaction committed, on the single notification thread, and hands it to the processor of its kind
 * (architecture-for-notification, #8). A rolled-back change is never taken. A failure is logged with the kind of the change only, and
 * the change stays saved: it is the change that counts, not its notification.
 */
@Service
public class NotificationDispatcher {

	private static final Logger log = LoggerFactory.getLogger(NotificationDispatcher.class);

	private final PostChangeProcessor posts;

	private final CommentChangeProcessor comments;

	private final DecisionChangeProcessor decisions;

	private final CircleChangeProcessor circles;

	public NotificationDispatcher(PostChangeProcessor posts, CommentChangeProcessor comments, DecisionChangeProcessor decisions,
			CircleChangeProcessor circles) {
		this.posts = posts;
		this.comments = comments;
		this.decisions = decisions;
		this.circles = circles;
	}

	@Async(AsyncConfig.NOTIFICATION_EXECUTOR)
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void onChange(ChangeEvent event) {
		try {
			route(event);
		}
		catch (RuntimeException ex) {
			log.warn("A notification for a {} was not written; the change is kept ({})", event.getClass().getSimpleName(),
					ex.getClass().getName());
		}
	}

	/** One processor per kind; the switch is exhaustive over the sealed events. */
	private void route(ChangeEvent event) {
		switch (event) {
			case ChangeEvent.PostBodyChanged e -> this.posts.process(e);
			case ChangeEvent.CommentPosted e -> this.comments.process(e);
			case ChangeEvent.DecisionChanged e -> this.decisions.process(e);
			case ChangeEvent.CircleInvited e -> this.circles.invited(e);
			case ChangeEvent.CircleMemberJoined e -> this.circles.joined(e);
			case ChangeEvent.CirclePostShared e -> this.circles.shared(e);
		}
	}

}
