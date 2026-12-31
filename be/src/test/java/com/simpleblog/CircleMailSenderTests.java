package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import com.simpleblog.component.CircleMailSender;
import com.simpleblog.dto.CircleMailParts;
import com.simpleblog.exception.CircleMailException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

/** The multipart message of a circle mail, and the failures a mail is refused with. */
@SuppressWarnings("unchecked")
class CircleMailSenderTests {

	private final JavaMailSender mailSender = mock(JavaMailSender.class);

	private final ObjectProvider<JavaMailSender> senders = mock(ObjectProvider.class);

	private final CircleMailSender sender = new CircleMailSender(this.senders, "from@example.com");

	private final CircleMailParts parts = new CircleMailParts("제목", "본문 텍스트", "<p>본문 HTML</p>");

	@BeforeEach
	void setUp() throws Exception {
		when(this.senders.getIfAvailable()).thenReturn(this.mailSender);
		when(this.mailSender.createMimeMessage()).thenAnswer((call) -> new MimeMessage(Session.getInstance(new Properties())));
	}

	/** The message as it is written to the server, so the headers of each part are the ones that are sent. */
	private static String wiredOf(MimeMessage message) throws Exception {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		message.writeTo(out);
		return out.toString(StandardCharsets.UTF_8);
	}

	@Test
	void theMailHasATextPartAndAnHtmlPartInUtf8() throws Exception {
		this.sender.send("to@example.com", this.parts);
		ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
		verify(this.mailSender).send(captor.capture());
		String wired = wiredOf(captor.getValue());
		assertThat(wired).contains("multipart/", "Content-Type: text/plain; charset=UTF-8", "Content-Type: text/html;charset=UTF-8");
		assertThat(captor.getValue().getAllRecipients()[0].toString()).isEqualTo("to@example.com");
	}

	@Test
	void aMissingMailServerFails() {
		when(this.senders.getIfAvailable()).thenReturn(null);
		assertThatThrownBy(() -> this.sender.send("to@example.com", this.parts)).isInstanceOf(CircleMailException.class);
	}

	@Test
	void aRefusedMailFailsWithoutNamingTheAddress() {
		doThrow(new MailSendException("refused for to@example.com")).when(this.mailSender).send(any(MimeMessage.class));
		assertThatThrownBy(() -> this.sender.send("to@example.com", this.parts))
			.isInstanceOf(CircleMailException.class)
			.hasMessageNotContaining("to@example.com");
	}

}
