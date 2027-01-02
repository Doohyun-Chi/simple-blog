package com.simpleblog.service;

import java.util.List;

import com.simpleblog.component.NotificationMessages;
import com.simpleblog.dto.ChangeEvent.CircleInvited;
import com.simpleblog.dto.ChangeEvent.CircleMemberJoined;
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
import com.simpleblog.repository.UserRepository;
import org.springframework.stereotype.Service;

/**
 * Processes the changes of a circle (architecture-for-notification, Event Generation): an invitation, a member who joined, and a post
 * listed in the circle. The recipients are the members as they are now, and a person is never told of their own change.
 */
@Service
public class CircleChangeProcessor {

	private static final List<AuditAction> UNLISTED = List.of(AuditAction.POST_UNPUBLISH, AuditAction.POST_UNLINK);

	private final CircleRepository circles;

	private final CircleMemberRepository members;

	private final UserRepository users;

	private final PostRepository posts;

	private final CirclePostRepository links;

	private final CircleAuditLogRepository audit;

	private final NotificationWriter writer;

	private final NotificationMessages messages;

	public CircleChangeProcessor(CircleRepository circles, CircleMemberRepository members, UserRepository users, PostRepository posts,
			CirclePostRepository links, CircleAuditLogRepository audit, NotificationWriter writer, NotificationMessages messages) {
		this.circles = circles;
		this.members = members;
		this.users = users;
		this.posts = posts;
		this.links = links;
		this.audit = audit;
		this.writer = writer;
		this.messages = messages;
	}

	/** The user registered with the invited address, if there is one; an address without a user gets the mail only. */
	public void invited(CircleInvited event) {
		Circle circle = this.circles.findById(event.circleId()).orElse(null);
		String email = CircleInvitationService.normalize(event.email());
		if (circle == null || email.isEmpty()) {
			return;
		}
		this.users.findByEmail(email)
			.filter((user) -> !event.actor().isPersonOf(user.id()))
			.ifPresent((user) -> this.writer.publish(user.id(), null, event.actor(), NotificationTitle.CIRCLE_INVITED,
					this.messages.circleInvited(event.actor(), circle)));
	}

	/** The other members are told of a new member; a user added without an invitation is told too. */
	public void joined(CircleMemberJoined event) {
		Circle circle = this.circles.findById(event.circleId()).orElse(null);
		if (circle == null) {
			return;
		}
		for (CircleMember member : this.members.findAllByCircleId(event.circleId())) {
			if (member.userId() != event.userId() && !event.actor().isPersonOf(member.userId())) {
				this.writer.publish(member.userId(), null, event.actor(), NotificationTitle.CIRCLE_MEMBER_JOINED,
						this.messages.memberJoined(event.userId(), circle));
			}
		}
		if (event.direct() && !event.actor().isPersonOf(event.userId())) {
			this.writer.publish(event.userId(), null, event.actor(), NotificationTitle.CIRCLE_ADDED,
					this.messages.circleAdded(event.actor(), circle));
		}
	}

	/** A post listed in the circle, told to the members who hold VIEW. Taken back and listed again, it is not told again. */
	public void shared(CirclePostShared event) {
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

	/** The post was taken out of the circle or back to draft before: the audit rows say so, and a republish is not told. */
	private boolean wasUnlisted(CirclePostShared event) {
		return this.audit.countOfActions(event.circleId(), event.postId(), UNLISTED) > 0;
	}

}
