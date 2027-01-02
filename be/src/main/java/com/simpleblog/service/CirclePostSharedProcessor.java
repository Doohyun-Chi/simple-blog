package com.simpleblog.service;

import java.util.List;

import com.simpleblog.component.NotificationMessages;
import com.simpleblog.dto.ChangeEvent.CirclePostShared;
import com.simpleblog.entity.AuditAction;
import com.simpleblog.entity.Circle;
import com.simpleblog.entity.CircleMember;
import com.simpleblog.entity.CirclePermission;
import com.simpleblog.entity.NotificationTitle;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.repository.CircleAuditLogRepository;
import com.simpleblog.repository.CircleMemberRepository;
import com.simpleblog.repository.CirclePostRepository;
import com.simpleblog.repository.CircleRepository;
import com.simpleblog.repository.PostRepository;
import org.springframework.stereotype.Service;

/**
 * Processes a post listed in a circle (architecture-for-notification, Event Generation): the members who hold VIEW are told. A post
 * taken back and listed again is not told again, and a person is never told of their own change.
 */
@Service
public class CirclePostSharedProcessor implements ChangeProcessor<CirclePostShared> {

	private static final List<AuditAction> UNLISTED = List.of(AuditAction.POST_UNPUBLISH, AuditAction.POST_UNLINK);

	private final CircleRepository circles;

	private final CircleMemberRepository members;

	private final PostRepository posts;

	private final CirclePostRepository links;

	private final CircleAuditLogRepository audit;

	private final NotificationWriter writer;

	private final NotificationMessages messages;

	public CirclePostSharedProcessor(CircleRepository circles, CircleMemberRepository members, PostRepository posts,
			CirclePostRepository links, CircleAuditLogRepository audit, NotificationWriter writer, NotificationMessages messages) {
		this.circles = circles;
		this.members = members;
		this.posts = posts;
		this.links = links;
		this.audit = audit;
		this.writer = writer;
		this.messages = messages;
	}

	@Override
	public Class<CirclePostShared> eventType() {
		return CirclePostShared.class;
	}

	@Override
	public void process(CirclePostShared event) {
		Circle circle = this.circles.findById(event.circleId()).orElse(null);
		Post post = this.posts.findById(event.postId()).orElse(null);
		if (circle == null || post == null || post.status() == PostStatus.DRAFT || !isListed(event) || wasUnlisted(event)) {
			return;
		}
		for (CircleMember member : this.members.findAllByCircleId(event.circleId())) {
			if (member.can(CirclePermission.VIEW) && !event.actor().isPersonOf(member.userId())) {
				this.writer.publish(member.userId(), post.id(), event.actor(), NotificationTitle.CIRCLE_POST_ADDED,
						this.messages.circlePostAdded(event.actor(), circle, post));
			}
		}
	}

	private boolean isListed(CirclePostShared event) {
		return this.links.existsByCircleIdAndPostId(event.circleId(), event.postId());
	}

	/**
	 * The post was taken out of the circle, back to draft, or moved on after it was shown there: the audit rows say so, and a republish is
	 * not told again. A post that was only a draft in the circle (moved away and back) is told once it is published.
	 */
	private boolean wasUnlisted(CirclePostShared event) {
		return this.audit.countOfActions(event.circleId(), event.postId(), UNLISTED) > 0
				|| this.audit.countOfShownBeforeMove(event.circleId(), event.postId()) > 0;
	}

}
