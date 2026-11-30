package com.simpleblog.component;

import com.simpleblog.dto.UserRegistered;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/** Tells Slack about each new user, off the sign-in request so a slow or failing Slack never delays it. */
@Component
public class SignUpNotifier {

	private final SlackWebhook slack;

	public SignUpNotifier(SlackWebhook slack) {
		this.slack = slack;
	}

	@Async
	@EventListener
	public void announce(UserRegistered user) {
		this.slack.post("New user signed up: %s (%s, id %d)".formatted(user.email(), user.provider(), user.id()));
	}

}
