package com.simpleblog.service;

import com.simpleblog.dto.AuditEvent;
import com.simpleblog.dto.ChangeActor;
import com.simpleblog.dto.ChangeEvent;
import com.simpleblog.dto.AuditReadEvent;
import com.simpleblog.dto.PostDeleted;
import com.simpleblog.entity.AuditAction;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.repository.CirclePostRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Publishes the audit events of posts (architecture-for-circle #112, #113). A change is published in its transaction; a read of a
 * signed-in reader is published as a read, see {@link AuditReadEvent}.
 */
@Component
public class PostAuditor {

	private final ApplicationEventPublisher events;

	private final UserService userService;

	private final CirclePostRepository linkRepository;

	public PostAuditor(ApplicationEventPublisher events, UserService userService, CirclePostRepository linkRepository) {
		this.events = events;
		this.userService = userService;
		this.linkRepository = linkRepository;
	}

	public void created(long userId, Post post) {
		this.events.publishEvent(AuditEvent.ofPost(userId, post.id(), AuditAction.POST_CREATE));
		publishedIfNow(userId, post, PostStatus.DRAFT);
	}

	/** An update, and a publish when the post was not published before it. */
	public void updated(long userId, Post post, PostStatus before) {
		this.events.publishEvent(AuditEvent.ofPost(userId, post.id(), AuditAction.POST_UPDATE));
		publishedIfNow(userId, post, before);
		if (before == PostStatus.PRIVATE && post.status() == PostStatus.DRAFT) {
			unpublished(userId, post);
		}
	}

	/** A delete, published by the post service before the row goes; the circle links are still there when this runs. */
	@EventListener
	public void deleted(PostDeleted event) {
		this.events.publishEvent(AuditEvent.ofPost(this.userService.currentViewerId(), event.postId(), AuditAction.POST_DELETE));
	}

	/** A read by a signed-in user; a public post is recorded only when a circle lists it (see the listener). */
	public Post read(long viewerId, Post post) {
		if (viewerId != UserService.ANONYMOUS) {
			this.events.publishEvent(new AuditReadEvent(AuditEvent.ofPost(viewerId, post.id(), AuditAction.POST_READ),
					post.status() == PostStatus.PUBLISH));
		}
		return post;
	}

	private void publishedIfNow(long userId, Post post, PostStatus before) {
		if (!isPublishedToItsReaders(before) && isPublishedToItsReaders(post.status())) {
			this.events.publishEvent(AuditEvent.ofPost(userId, post.id(), AuditAction.POST_PUBLISH));
			this.linkRepository.listCircleIdsOf(post.id()).forEach((circleId) -> this.events.publishEvent(
				new ChangeEvent.CirclePostShared(circleId, post.id(), ChangeActor.current(userId))));
		}
	}

	/**
	 * A circle post taken back to draft. The post is a draft now, so it would be recorded with no circle; this is recorded in each
	 * circle the post is listed in (architecture-for-circle #145).
	 */
	private void unpublished(long userId, Post post) {
		this.linkRepository.listCircleIdsOf(post.id())
			.forEach((circleId) -> this.events.publishEvent(AuditEvent.ofCirclePost(userId, circleId, post.id(),
					AuditAction.POST_UNPUBLISH)));
	}

	/** Published to its readers: to everyone (publish), or to the members of its circle (private). A draft is read by its author only. */
	private static boolean isPublishedToItsReaders(PostStatus status) {
		return status == PostStatus.PUBLISH || status == PostStatus.PRIVATE;
	}

}
