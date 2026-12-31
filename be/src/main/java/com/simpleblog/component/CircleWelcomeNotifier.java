package com.simpleblog.component;

import com.simpleblog.dto.CircleWelcomeMail;
import com.simpleblog.exception.CircleMailException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sends the welcome mail to a member who was added. It runs after the adding is committed and off the request thread, so the member
 * stays when the mail fails; the failure is logged with the circle and the user id, never the address.
 */
@Component
public class CircleWelcomeNotifier {

	private static final Logger LOG = LoggerFactory.getLogger(CircleWelcomeNotifier.class);

	private final CircleMailComposer composer;

	private final CircleMailSender sender;

	public CircleWelcomeNotifier(CircleMailComposer composer, CircleMailSender sender) {
		this.composer = composer;
		this.sender = sender;
	}

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void welcome(CircleWelcomeMail mail) {
		try {
			this.sender.send(mail.to(), this.composer.welcome(mail));
		}
		catch (CircleMailException ex) {
			LOG.warn("The welcome mail of circle {} to user {} was not sent", mail.slug(), mail.userId());
		}
	}

}
