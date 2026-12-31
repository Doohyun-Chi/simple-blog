package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import com.simpleblog.component.CircleMailComposer;
import com.simpleblog.dto.CircleInvitationMail;
import com.simpleblog.dto.CircleMailParts;
import com.simpleblog.dto.CircleWelcomeMail;
import org.junit.jupiter.api.Test;
import org.springframework.web.util.UriUtils;

/**
 * The invitation and welcome mails: both parts are there, every holder is filled, the HTML part escapes the values and the text part
 * keeps them. The tests do not assert the wording of the templates, only the values that the mail carries.
 */
class CircleMailComposerTests {

	private static final String BASE = "https://blog.example";

	private final CircleMailComposer composer = new CircleMailComposer(BASE);

	private static CircleInvitationMail invitation(String name, String description) {
		return new CircleInvitationMail("to@example.com", name, description, "초대자", "tok123", LocalDateTime.of(2027, 1, 30, 0, 0));
	}

	private static CircleWelcomeMail welcome(String name, String description, String adderNick) {
		return new CircleWelcomeMail(104, "to@example.com", "team-alpha", name, description, adderNick);
	}

	@Test
	void theInvitationHasATextPartAndAnHtmlPartWithNoHolderLeft() {
		CircleMailParts parts = this.composer.invitation(invitation("팀 알파", "설명"));
		assertThat(parts.text()).isNotBlank().doesNotContain("{{");
		assertThat(parts.html()).isNotBlank().doesNotContain("{{");
	}

	@Test
	void theJoinLinkOfTheInvitationIsInBothParts() {
		CircleMailParts parts = this.composer.invitation(invitation("팀 알파", "설명"));
		assertThat(parts.html()).contains(BASE + "/circle/gate?token=tok123");
		assertThat(parts.text()).contains(BASE + "/circle/gate?token=tok123");
	}

	@Test
	void theHtmlEscapesANameWithMarkupAndTheTextKeepsIt() {
		String name = "<b>팀 & \"알파\"</b>";
		CircleMailParts parts = this.composer.invitation(invitation(name, "설명"));
		assertThat(parts.html()).doesNotContain("<b>팀").contains("&lt;b&gt;팀 &amp;");
		assertThat(parts.text()).contains(name);
	}

	@Test
	void aMissingDescriptionIsFilledWithTheStandardOne() {
		CircleMailParts parts = this.composer.invitation(invitation("팀 알파", null));
		assertThat(parts.text()).contains(CircleMailComposer.DEFAULT_DESCRIPTION).doesNotContain("null");
		assertThat(parts.html()).contains(CircleMailComposer.DEFAULT_DESCRIPTION).doesNotContain("null");
	}

	@Test
	void theInitialIsTheFirstCodePointAndNotTheFirstChar() {
		// U+20000 is written as a surrogate pair in Java, so its first char alone is not the character.
		CircleMailParts parts = this.composer.invitation(invitation("\uD840\uDC00알파", "설명"));
		assertThat(parts.html()).contains("\uD840\uDC00");
	}

	@Test
	void theSubjectsNameTheCircle() {
		assertThat(this.composer.invitation(invitation("팀 알파", "설명")).subject()).contains("팀 알파");
		assertThat(this.composer.welcome(welcome("팀 알파", "설명", "관리자")).subject()).contains("팀 알파");
	}

	@Test
	void theWelcomeMailHasBothPartsAndTheLinkToTheCircle() {
		CircleMailParts parts = this.composer.welcome(welcome("팀 알파", "설명", "관리자"));
		assertThat(parts.text()).contains(BASE + "/circle/team-alpha").doesNotContain("{{");
		assertThat(parts.html()).contains(BASE + "/circle/team-alpha").doesNotContain("{{");
	}

	@Test
	void aKoreanSlugIsPercentEncodedInTheCircleLinkOfBothParts() {
		String encoded = UriUtils.encodePathSegment("팀-알파", StandardCharsets.UTF_8);
		CircleWelcomeMail mail = new CircleWelcomeMail(104, "to@example.com", "팀-알파", "팀 알파", "설명", "관리자");
		CircleMailParts parts = this.composer.welcome(mail);
		assertThat(parts.text()).contains(BASE + "/circle/" + encoded).doesNotContain("팀-알파");
		assertThat(parts.html()).contains(BASE + "/circle/" + encoded);
	}

	@Test
	void aMissingAdderNickAndDescriptionAreFilled() {
		CircleMailParts parts = this.composer.welcome(welcome("팀 알파", null, null));
		assertThat(parts.text()).doesNotContain("{{").doesNotContain("null");
		assertThat(parts.html()).doesNotContain("{{").doesNotContain("null");
	}

}
