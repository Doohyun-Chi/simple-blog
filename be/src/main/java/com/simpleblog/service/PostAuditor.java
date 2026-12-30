package com.simpleblog.service;

import com.simpleblog.dto.AuditEvent;
import com.simpleblog.dto.AuditReadEvent;
import com.simpleblog.dto.PostDeleted;
import com.simpleblog.entity.AuditAction;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostStatus;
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

	public PostAuditor(ApplicationEventPublisher events, UserService userService) {
		this.events = events;
		this.userService = userService;
	}

	public void created(long userId, Post post) {
		this.events.publishEvent(AuditEvent.ofPost(userId, post.id(), AuditAction.POST_CREATE));
		publishedIfNow(userId, post, PostStatus.DRAFT);
	}

	/** An update, and a publish when the post was not published before it. */
	public void updated(long userId, Post post, PostStatus before) {
		this.events.publishEvent(AuditEvent.ofPost(userId, post.id(), AuditAction.POST_UPDATE));
		publishedIfNow(userId, post, before);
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
		if (before != PostStatus.PUBLISH && post.status() == PostStatus.PUBLISH) {
			this.events.publishEvent(AuditEvent.ofPost(userId, post.id(), AuditAction.POST_PUBLISH));
		}
	}

}
