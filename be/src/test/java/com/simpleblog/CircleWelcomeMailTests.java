package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Properties;

import com.simpleblog.component.CircleInvitationTokens;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The welcome mail of a member who was added: sent after the adding is committed, and kept apart from the request. A failed mail
 * keeps the member; accepting an invitation sends no welcome mail. The class commits its writes, as production does, and clears its
 * tables before and after each test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Sql(statements = CircleMailFailureTables.CLEAN, executionPhase = ExecutionPhase.BEFORE_TEST_METHOD)
@Sql(statements = CircleFixtures.SQL, executionPhase = ExecutionPhase.BEFORE_TEST_METHOD)
@Sql(statements = CircleMailFailureTables.CLEAN, executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
class CircleWelcomeMailTests {

	private static final String MEMBERS = "/public/api/v1/circles/team-alpha/members";

	private static final String TOKEN = "welcome-token-1";

	private static final String OUTSIDER = "outsider@example.com";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@MockitoBean
	private JavaMailSender mailSender;

	@BeforeEach
	void setUp() {
		when(this.mailSender.createMimeMessage()).thenAnswer((call) -> new MimeMessage(Session.getInstance(new Properties())));
	}

	/** Adds the outsider to team-alpha as the Captain. */
	private void addOutsider() throws Exception {
		this.mockMvc.perform(post(MEMBERS).with(TestUsers.signedInWithId("captain@example.com", 101)).with(csrf())
			.contentType(MediaType.APPLICATION_JSON).content("{\"userId\": 104}"))
			.andExpect(status().isCreated());
	}

	private Integer membershipOfOutsider() {
		return this.jdbcTemplate.queryForObject(
				"select count(*) from tb_circle_member where CIRCLE_ID = 1 and USER_ID = 104", Integer.class);
	}

	@Test
	void addingAMemberSendsTheWelcomeMailToTheMemberAfterTheCommit() throws Exception {
		addOutsider();
		ArgumentCaptor<MimeMessage> sent = ArgumentCaptor.forClass(MimeMessage.class);
		verify(this.mailSender, timeout(5000)).send(sent.capture());
		assertThat(sent.getValue().getAllRecipients()[0].toString()).isEqualTo(OUTSIDER);
		assertThat(membershipOfOutsider()).isEqualTo(1);
	}

	@Test
	void aFailedWelcomeMailKeepsTheMember() throws Exception {
		doThrow(new MailSendException("refused")).when(this.mailSender).send(any(MimeMessage.class));
		addOutsider();
		verify(this.mailSender, timeout(5000)).send(any(MimeMessage.class));
		assertThat(membershipOfOutsider()).isEqualTo(1);
	}

	@Test
	void acceptingAnInvitationSendsNoWelcomeMail() throws Exception {
		this.jdbcTemplate.update("insert into tb_circle_invitation (CIRCLE_ID, EMAIL, TOKEN_HASH, INVITER_USER_ID, EXPIRES_DATETIME, "
				+ "CREATED_DATETIME) values (1, ?, ?, 101, '2027-01-30 00:00:00', '2026-12-31 00:00:00')",
				OUTSIDER, CircleInvitationTokens.hashOf(TOKEN));
		this.mockMvc.perform(post("/public/api/v1/circle-invitations/" + TOKEN + "/membership")
			.with(TestUsers.signedInWithId(OUTSIDER, 104)).with(csrf()))
			.andExpect(status().is2xxSuccessful());
		assertThat(membershipOfOutsider()).isEqualTo(1);
		verify(this.mailSender, after(500).never()).send(any(MimeMessage.class));
	}

}
