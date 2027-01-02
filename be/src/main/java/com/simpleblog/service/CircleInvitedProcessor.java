package com.simpleblog.service;

import com.simpleblog.component.NotificationMessages;
import com.simpleblog.dto.ChangeEvent.CircleInvited;
import com.simpleblog.entity.Circle;
import com.simpleblog.entity.NotificationTitle;
import com.simpleblog.repository.CircleRepository;
import com.simpleblog.repository.UserRepository;
import org.springframework.stereotype.Service;

/**
 * Processes an invitation to a circle (architecture-for-notification, Event Generation): the user registered with the invited address
 * is told. An address without a user gets the mail only, and a person is never told of their own invitation.
 */
@Service
public class CircleInvitedProcessor implements ChangeProcessor<CircleInvited> {

	private final CircleRepository circles;

	private final UserRepository users;

	private final NotificationWriter writer;

	private final NotificationMessages messages;

	public CircleInvitedProcessor(CircleRepository circles, UserRepository users, NotificationWriter writer,
			NotificationMessages messages) {
		this.circles = circles;
		this.users = users;
		this.writer = writer;
		this.messages = messages;
	}

	@Override
	public Class<CircleInvited> eventType() {
		return CircleInvited.class;
	}

	@Override
	public void process(CircleInvited event) {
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

}
