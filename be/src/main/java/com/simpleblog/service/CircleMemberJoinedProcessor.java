package com.simpleblog.service;

import com.simpleblog.component.NotificationMessages;
import com.simpleblog.dto.ChangeEvent.CircleMemberJoined;
import com.simpleblog.entity.Circle;
import com.simpleblog.entity.CircleMember;
import com.simpleblog.entity.NotificationTitle;
import com.simpleblog.repository.CircleMemberRepository;
import com.simpleblog.repository.CircleRepository;
import org.springframework.stereotype.Service;

/**
 * Processes a member who joined a circle (architecture-for-notification, Event Generation): the other members are told of the new
 * member, and a user added without an invitation is told too. A person is never told of their own change.
 */
@Service
public class CircleMemberJoinedProcessor implements ChangeProcessor<CircleMemberJoined> {

	private final CircleRepository circles;

	private final CircleMemberRepository members;

	private final NotificationWriter writer;

	private final NotificationMessages messages;

	public CircleMemberJoinedProcessor(CircleRepository circles, CircleMemberRepository members, NotificationWriter writer,
			NotificationMessages messages) {
		this.circles = circles;
		this.members = members;
		this.writer = writer;
		this.messages = messages;
	}

	@Override
	public Class<CircleMemberJoined> eventType() {
		return CircleMemberJoined.class;
	}

	@Override
	public void process(CircleMemberJoined event) {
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

}
