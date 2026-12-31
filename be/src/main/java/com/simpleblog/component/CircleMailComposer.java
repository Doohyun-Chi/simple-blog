package com.simpleblog.component;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;

import com.simpleblog.dto.CircleInvitationMail;
import com.simpleblog.dto.CircleMailParts;
import com.simpleblog.dto.CircleWelcomeMail;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriUtils;

/**
 * Makes the invitation and the welcome mails of a circle as their text and HTML parts, from the templates in templates/mail. The HTML
 * values are HTML-escaped, the text values are not. A circle without a description is shown with a standard sentence.
 */
@Component
public class CircleMailComposer {

	public static final String DEFAULT_DESCRIPTION = "함께 글을 쓰고 이야기하는 공간입니다.";

	private static final String UNKNOWN_NICK = "회원";

	private static final DateTimeFormatter EXPIRY = DateTimeFormatter.ofPattern("yyyy년 M월 d일", Locale.KOREA);

	private static final String INVITATION_HTML = "templates/mail/circle-invitation.html";

	private static final String INVITATION_TEXT = "templates/mail/circle-invitation.txt";

	private static final String WELCOME_HTML = "templates/mail/circle-welcome.html";

	private static final String WELCOME_TEXT = "templates/mail/circle-welcome.txt";

	private final String invitationHtml = TemplateHolders.load(INVITATION_HTML);

	private final String invitationText = TemplateHolders.load(INVITATION_TEXT);

	private final String welcomeHtml = TemplateHolders.load(WELCOME_HTML);

	private final String welcomeText = TemplateHolders.load(WELCOME_TEXT);

	private final String baseUrl;

	public CircleMailComposer(@Value("${simpleblog.mail.base-url}") String baseUrl) {
		this.baseUrl = baseUrl;
	}

	public CircleMailParts invitation(CircleInvitationMail mail) {
		Map<String, String> values = Map.of(
				"homeUrl", this.baseUrl,
				"circleName", mail.circleName(),
				"circleInitial", initialOf(mail.circleName()),
				"circleDescription", descriptionOf(mail.circleDescription()),
				"inviterNick", nickOf(mail.inviterNick()),
				"joinUrl", this.baseUrl + "/circle/gate?token=" + mail.token(),
				"expiresOn", mail.expires().format(EXPIRY));
		return parts("[써클 초대] " + mail.circleName(), this.invitationText, this.invitationHtml, values);
	}

	public CircleMailParts welcome(CircleWelcomeMail mail) {
		Map<String, String> values = Map.of(
				"homeUrl", this.baseUrl,
				"circleName", mail.circleName(),
				"circleInitial", initialOf(mail.circleName()),
				"circleDescription", descriptionOf(mail.circleDescription()),
				"adderNick", nickOf(mail.adderNick()),
				"circleUrl", this.baseUrl + "/circle/" + UriUtils.encodePathSegment(mail.slug(), StandardCharsets.UTF_8));
		return parts("[써클 환영] " + mail.circleName(), this.welcomeText, this.welcomeHtml, values);
	}

	private CircleMailParts parts(String subject, String text, String html, Map<String, String> values) {
		return new CircleMailParts(subject,
				TemplateHolders.fill(text, values, UnaryOperator.identity()),
				TemplateHolders.fill(html, values, HtmlUtils::htmlEscape));
	}

	/** The first code point of the name, so a name that starts with a character outside the BMP is not cut in half. */
	private static String initialOf(String name) {
		return name.isEmpty() ? "" : new String(Character.toChars(name.codePointAt(0)));
	}

	private static String descriptionOf(String description) {
		return description == null || description.isBlank() ? DEFAULT_DESCRIPTION : description;
	}

	private static String nickOf(String nick) {
		return nick == null ? UNKNOWN_NICK : nick;
	}

}
