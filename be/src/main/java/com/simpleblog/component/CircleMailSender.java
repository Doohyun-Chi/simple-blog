package com.simpleblog.component;

import java.nio.charset.StandardCharsets;

import com.simpleblog.dto.CircleMailParts;
import com.simpleblog.exception.CircleMailException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Sends a circle mail as one multipart/alternative message in UTF-8, the text part and the HTML part. Without a configured mail
 * server, or when the server refuses the mail, the send fails with {@link CircleMailException}, which names no address.
 */
@Component
public class CircleMailSender {

	private final ObjectProvider<JavaMailSender> senders;

	private final String from;

	public CircleMailSender(ObjectProvider<JavaMailSender> senders, @Value("${simpleblog.mail.from}") String from) {
		this.senders = senders;
		this.from = from;
	}

	public void send(String to, CircleMailParts parts) {
		JavaMailSender sender = this.senders.getIfAvailable();
		if (sender == null) {
			throw new CircleMailException("No mail server is configured");
		}
		try {
			sender.send(messageOf(sender, to, parts));
		}
		catch (MailException | MessagingException ex) {
			throw new CircleMailException("The circle mail could not be sent");
		}
	}

	private MimeMessage messageOf(JavaMailSender sender, String to, CircleMailParts parts) throws MessagingException {
		MimeMessage message = sender.createMimeMessage();
		MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
		helper.setFrom(this.from);
		helper.setTo(to);
		helper.setSubject(parts.subject());
		helper.setText(parts.text(), parts.html());
		return message;
	}

}
