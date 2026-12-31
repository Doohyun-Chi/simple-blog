package com.simpleblog;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Properties;

import com.simpleblog.dto.CircleMemberInput;
import com.simpleblog.service.CircleMemberService;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.transaction.annotation.Transactional;

/**
 * The welcome mail waits for the commit: while the adding is still in its transaction, the mail is not sent. This class is
 * transactional, so the adding is rolled back and never committed; the mail must not go out at all.
 */
@SpringBootTest
@Transactional
@Sql(statements = CircleFixtures.SQL, executionPhase = ExecutionPhase.BEFORE_TEST_METHOD)
class CircleWelcomeTransactionTests {

	@Autowired
	private CircleMemberService members;

	@MockitoBean
	private JavaMailSender mailSender;

	@BeforeEach
	void setUp() {
		when(this.mailSender.createMimeMessage()).thenAnswer((call) -> new MimeMessage(Session.getInstance(new Properties())));
	}

	@Test
	void theWelcomeMailIsNotSentWhileTheAddingIsNotCommitted() {
		this.members.add("team-alpha", 101, new CircleMemberInput(104L, null, null));
		verify(this.mailSender, after(500).never()).send(any(MimeMessage.class));
	}

}
