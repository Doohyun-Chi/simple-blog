package com.simpleblog.component;

import com.simpleblog.dto.CircleInvitationMail;
import com.simpleblog.exception.CircleMailException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Sends the invitation mail. The mail holds the circle's name and description, the inviter's nick name and the join link; it holds
 * no post content. Without a configured mail server, or when the server refuses the mail, the send fails with
 * {@link CircleMailException}.
 */
@Component
public class CircleInvitationMailer {

	private final ObjectProvider<JavaMailSender> senders;

	private final String from;

	private final String baseUrl;

	public CircleInvitationMailer(ObjectProvider<JavaMailSender> senders,
			@Value("${simpleblog.mail.from}") String from,
			@Value("${simpleblog.mail.base-url}") String baseUrl) {
		this.senders = senders;
		this.from = from;
		this.baseUrl = baseUrl;
	}

	public void send(CircleInvitationMail mail) {
		JavaMailSender sender = this.senders.getIfAvailable();
		if (sender == null) {
			throw new CircleMailException("No mail server is configured");
		}
		try {
			sender.send(messageOf(mail));
		} catch (MailException ex) {
			throw new CircleMailException("The invitation mail could not be sent");
		}
	}

	private SimpleMailMessage messageOf(CircleInvitationMail mail) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(this.from);
		message.setTo(mail.to());
		message.setSubject("[써클 초대] " + mail.circleName());
		message.setText(bodyOf(mail));
		return message;
	}

	private String bodyOf(CircleInvitationMail mail) {
		return String.join("\n",
				mail.inviterNick() + "님이 써클 \"" + mail.circleName() + "\"에 초대했습니다.",
				"",
				mail.circleDescription() == null ? "" : mail.circleDescription(),
				"",
				"참여하기: " + this.baseUrl + "/circle/gate?token=" + mail.token(),
				"이 링크는 30일 동안 한 번만 쓸 수 있습니다.");
	}

}
