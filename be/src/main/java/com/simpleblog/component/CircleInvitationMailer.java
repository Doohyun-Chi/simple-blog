package com.simpleblog.component;

import com.simpleblog.dto.CircleInvitationMail;
import org.springframework.stereotype.Component;

/**
 * Sends the invitation mail: an HTML mail with its text part, carrying the circle, the inviter's nick name, the join link and the day
 * the link stops working. It holds no post content. A failed send throws {@link com.simpleblog.exception.CircleMailException}.
 */
@Component
public class CircleInvitationMailer {

	private final CircleMailComposer composer;

	private final CircleMailSender sender;

	public CircleInvitationMailer(CircleMailComposer composer, CircleMailSender sender) {
		this.composer = composer;
		this.sender = sender;
	}

	public void send(CircleInvitationMail mail) {
		this.sender.send(mail.to(), this.composer.invitation(mail));
	}

}
