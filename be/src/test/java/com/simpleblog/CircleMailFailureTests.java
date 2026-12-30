package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.simpleblog.component.CircleInvitationMailer;
import com.simpleblog.component.CircleInvitationTokens;
import com.simpleblog.dto.CircleInvitationMail;
import com.simpleblog.exception.CircleMailException;
import java.util.Arrays;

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
import org.springframework.test.web.servlet.ResultActions;

/**
 * A failed invitation mail: the invitation is saved and committed before the mail goes out, so a failed mail leaves it pending and the
 * answer is 503. A retry of the request replaces it with a new token. The class is not transactional, because the writes are
 * committed in production; it clears its tables before and after each test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Sql(statements = CircleMailFailureTables.CLEAN, executionPhase = ExecutionPhase.BEFORE_TEST_METHOD)
@Sql(statements = CircleFixtures.SQL, executionPhase = ExecutionPhase.BEFORE_TEST_METHOD)
@Sql(statements = CircleMailFailureTables.CLEAN, executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
class CircleMailFailureTests {

	private static final String INVITATIONS = "/public/api/v1/circles/team-alpha/invitations";

	private static final String FAILED = "The invitation mail could not be sent";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@MockitoBean
	private CircleInvitationMailer mailer;

	/** Posts the invitation request of these addresses as the Captain. */
	private ResultActions postInvitation(String... emails) throws Exception {
		String list = String.join(", ", Arrays.stream(emails).map((email) -> "\"" + email + "\"").toList());
		return this.mockMvc.perform(post(INVITATIONS).with(TestUsers.signedInWithId("captain@example.com", 101)).with(csrf())
			.contentType(MediaType.APPLICATION_JSON).content("{\"emails\": [" + list + "]}"));
	}

	/** The number of pending invitations of the address, and the token hash of the newest one. */
	private Integer pendingOf(String email) {
		return this.jdbcTemplate.queryForObject(
				"select count(*) from tb_circle_invitation where EMAIL = ? and USED_DATETIME is null", Integer.class, email);
	}

	private String pendingHashOf(String email) {
		return this.jdbcTemplate.queryForObject(
				"select TOKEN_HASH from tb_circle_invitation where EMAIL = ? and USED_DATETIME is null", String.class, email);
	}

	@Test
	void aFailedMailAnswersUnavailableAndLeavesThePendingInvitation() throws Exception {
		doThrow(new CircleMailException(FAILED)).when(this.mailer).send(any());
		postInvitation("newbie@example.com").andExpect(status().isServiceUnavailable());
		assertThat(pendingOf("newbie@example.com")).isEqualTo(1);
	}

	@Test
	void aRetriedRequestReplacesThePendingInvitationWithANewToken() throws Exception {
		doThrow(new CircleMailException(FAILED)).doNothing().when(this.mailer).send(any());
		postInvitation("newbie@example.com").andExpect(status().isServiceUnavailable());
		ArgumentCaptor<CircleInvitationMail> first = ArgumentCaptor.forClass(CircleInvitationMail.class);
		verify(this.mailer, atLeastOnce()).send(first.capture());
		String failedHash = CircleInvitationTokens.hashOf(first.getValue().token());

		postInvitation("newbie@example.com").andExpect(status().isCreated());
		assertThat(pendingOf("newbie@example.com")).isEqualTo(1);
		assertThat(pendingHashOf("newbie@example.com")).isNotEqualTo(failedHash);
	}

	@Test
	void aFailureOnASecondAddressKeepsTheFirstNewAndTheThirdPrevious() throws Exception {
		postInvitation("third@example.com").andExpect(status().isCreated());
		ArgumentCaptor<CircleInvitationMail> sent = ArgumentCaptor.forClass(CircleInvitationMail.class);
		verify(this.mailer, times(1)).send(sent.capture());
		String thirdBefore = pendingHashOf("third@example.com");

		doNothing().doThrow(new CircleMailException(FAILED)).when(this.mailer).send(any());
		postInvitation("first@example.com", "second@example.com", "third@example.com").andExpect(status().isServiceUnavailable());

		ArgumentCaptor<CircleInvitationMail> all = ArgumentCaptor.forClass(CircleInvitationMail.class);
		verify(this.mailer, times(3)).send(all.capture());
		String firstToken = all.getAllValues().get(1).token();
		assertThat(pendingOf("first@example.com")).isEqualTo(1);
		assertThat(pendingHashOf("first@example.com")).isEqualTo(CircleInvitationTokens.hashOf(firstToken));
		assertThat(pendingOf("second@example.com")).isEqualTo(1);
		assertThat(pendingHashOf("third@example.com")).isEqualTo(thirdBefore);
	}

}
