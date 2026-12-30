package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.simpleblog.component.CircleInvitationMailer;
import com.simpleblog.component.CircleInvitationTokens;
import com.simpleblog.dto.CircleInvitationMail;
import com.simpleblog.exception.CircleMailException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.web.servlet.MockMvc;

/**
 * A failed invitation mail: the answer is 503, and the invitations of the addresses are as they were. The writes are committed here,
 * as they are in production, so the class is not transactional; it clears its tables before and after each test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Sql(statements = CircleMailFailureTables.CLEAN, executionPhase = ExecutionPhase.BEFORE_TEST_METHOD)
@Sql(statements = CircleFixtures.SQL, executionPhase = ExecutionPhase.BEFORE_TEST_METHOD)
@Sql(statements = CircleMailFailureTables.CLEAN, executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
class CircleMailFailureTests {

	private static final String INVITATIONS = "/public/api/v1/circles/team-alpha/invitations";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@MockitoBean
	private CircleInvitationMailer mailer;

	private void invite(String email) throws Exception {
		this.mockMvc.perform(post(INVITATIONS).with(TestUsers.signedInWithId("captain@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"emails\": [\"" + email + "\"]}"))
			.andReturn();
	}

	@Test
	void aFailedMailAnswersUnavailableAndLeavesNoInvitation() throws Exception {
		doThrow(new CircleMailException("The invitation mail could not be sent")).when(this.mailer).send(any());
		this.mockMvc.perform(post(INVITATIONS).with(TestUsers.signedInWithId("captain@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"emails\": [\"newbie@example.com\"]}"))
			.andExpect(status().isServiceUnavailable());
		Integer rows = this.jdbcTemplate.queryForObject("select count(*) from tb_circle_invitation", Integer.class);
		assertThat(rows).isZero();
	}

	@Test
	void aFailedMailKeepsThePendingInvitationOfTheAddress() throws Exception {
		invite("newbie@example.com");
		ArgumentCaptor<CircleInvitationMail> sent = ArgumentCaptor.forClass(CircleInvitationMail.class);
		verify(this.mailer, atLeastOnce()).send(sent.capture());
		String keptHash = CircleInvitationTokens.hashOf(sent.getValue().token());

		doThrow(new CircleMailException("The invitation mail could not be sent")).when(this.mailer).send(any());
		this.mockMvc.perform(post(INVITATIONS).with(TestUsers.signedInWithId("captain@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"emails\": [\"newbie@example.com\"]}"))
			.andExpect(status().isServiceUnavailable());

		Integer pending = this.jdbcTemplate.queryForObject(
				"select count(*) from tb_circle_invitation where EMAIL = ? and USED_DATETIME is null and TOKEN_HASH = ?",
				Integer.class, "newbie@example.com", keptHash);
		assertThat(pending).isEqualTo(1);
	}

}
