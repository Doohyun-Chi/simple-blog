package com.simpleblog;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Arrays;
import java.util.stream.IntStream;

import com.simpleblog.component.CircleInvitationMailer;
import com.simpleblog.dto.CircleInvitationMail;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * The circle invitations, sent and accepted, against H2 with {@link CircleFixtures}. The mail sender is replaced by a mock, so no mail
 * is sent. The mail-failure cases are in {@link CircleInvitationMailFailureTests}, which commits its writes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = CircleFixtures.SQL)
class CircleInvitationControllerTests {

	private static final String INVITATIONS = "/public/api/v1/circles/team-alpha/invitations";

	private static final String ACCEPT = "/public/api/v1/circle-invitations/%s/membership";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	@MockitoBean
	private CircleInvitationMailer mailer;

	private static OidcLoginRequestPostProcessor captain() {
		return TestUsers.signedInWithId("captain@example.com", 101);
	}

	private static OidcLoginRequestPostProcessor editor() {
		return TestUsers.signedInWithId("editor@example.com", 102);
	}

	private static OidcLoginRequestPostProcessor reader() {
		return TestUsers.signedInWithId("reader@example.com", 103);
	}

	private static OidcLoginRequestPostProcessor outsider() {
		return TestUsers.signedInWithId("outsider@example.com", 104);
	}

	private static OidcLoginRequestPostProcessor newbie() {
		return TestUsers.signedInWithId("newbie@example.com", 105);
	}

	/** The JSON body of the request for these addresses. */
	private static String bodyOf(String... emails) {
		return "{\"emails\": [" + Arrays.stream(emails).map((email) -> "\"" + email + "\"").reduce((a, b) -> a + ", " + b).orElse("")
			+ "]}";
	}

	/** Invites the address as the Captain and returns the token of the mail that was sent. */
	private String invite(String email) throws Exception {
		this.mockMvc.perform(post(INVITATIONS).with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(bodyOf(email)))
			.andExpect(status().isCreated());
		ArgumentCaptor<CircleInvitationMail> captor = ArgumentCaptor.forClass(CircleInvitationMail.class);
		verify(this.mailer, atLeastOnce()).send(captor.capture());
		return captor.getValue().token();
	}

	private Integer countOf(String sql, Object... args) {
		return this.jdbcTemplate.queryForObject(sql, Integer.class, args);
	}

	@Test
	void invitesAnAddressOnlyWithTheInvitePermission() throws Exception {
		this.mockMvc.perform(post(INVITATIONS).with(reader()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(bodyOf("newbie@example.com")))
			.andExpect(status().isForbidden());
		this.mockMvc.perform(post(INVITATIONS).with(editor()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(bodyOf("newbie@example.com")))
			.andExpect(status().isForbidden());
		this.mockMvc.perform(post(INVITATIONS).with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(bodyOf("newbie@example.com")))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.invitations[0].email").value("newbie@example.com"))
			.andExpect(jsonPath("$.invitations[0].expiresDate").exists());
	}

	@Test
	void normalizesAddressesAndSendsOneInvitationPerUniqueAddress() throws Exception {
		this.mockMvc.perform(post(INVITATIONS).with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(bodyOf("  Newbie@Example.com ", "newbie@example.com")))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.invitations", hasSize(1)))
			.andExpect(jsonPath("$.invitations[0].email").value("newbie@example.com"));
		verify(this.mailer, times(1)).send(any());
	}

	@Test
	void refusesTheWholeRequestWhenAnAddressIsNotAnEmailAddress() throws Exception {
		this.mockMvc.perform(post(INVITATIONS).with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(bodyOf("ok@example.com", "not-an-email")))
			.andExpect(status().isBadRequest());
		verify(this.mailer, never()).send(any());
		Integer rows = countOf("select count(*) from tb_circle_invitation");
		org.assertj.core.api.Assertions.assertThat(rows).isZero();
	}

	@Test
	void refusesAnEmptyListAndMoreThanTwentyAddresses() throws Exception {
		this.mockMvc.perform(post(INVITATIONS).with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"emails\": []}"))
			.andExpect(status().isBadRequest());
		String[] twentyOne = IntStream.rangeClosed(1, 21).mapToObj((i) -> "u" + i + "@example.com").toArray(String[]::new);
		this.mockMvc.perform(post(INVITATIONS).with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(bodyOf(twentyOne)))
			.andExpect(status().isBadRequest());
	}

	@Test
	void answersANonMemberWithNotFound() throws Exception {
		this.mockMvc.perform(post(INVITATIONS).with(outsider()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(bodyOf("newbie@example.com")))
			.andExpect(status().isNotFound());
	}

	@Test
	void replacesThePendingInvitationOfAnAddress() throws Exception {
		String first = invite("newbie@example.com");
		String second = invite("newbie@example.com");
		Integer pending = countOf("select count(*) from tb_circle_invitation where EMAIL = ? and USED_DATETIME is null",
				"newbie@example.com");
		org.assertj.core.api.Assertions.assertThat(pending).isEqualTo(1);
		this.mockMvc.perform(post(ACCEPT.formatted(first)).with(newbie()).with(csrf())).andExpect(status().isNotFound());
		this.mockMvc.perform(post(ACCEPT.formatted(second)).with(newbie()).with(csrf())).andExpect(status().isCreated());
	}

	@Test
	void acceptsTheInvitationAndMakesTheUserACrewEditor() throws Exception {
		String token = invite("newbie@example.com");
		this.mockMvc.perform(post(ACCEPT.formatted(token)).with(newbie()).with(csrf()))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.slug").value("team-alpha"));
		var row = this.jdbcTemplate.queryForMap(
				"select ROLE, PERMISSION_GROUP, PERMISSIONS from tb_circle_member where CIRCLE_ID = 1 and USER_ID = 105");
		org.assertj.core.api.Assertions.assertThat(row.get("ROLE")).isEqualTo("CREW");
		org.assertj.core.api.Assertions.assertThat(row.get("PERMISSION_GROUP")).isEqualTo("EDITOR");
		org.assertj.core.api.Assertions.assertThat(row.get("PERMISSIONS")).isEqualTo("");
	}

	@Test
	void answersAUsedOrExpiredInvitationWithGone() throws Exception {
		String token = invite("newbie@example.com");
		this.mockMvc.perform(post(ACCEPT.formatted(token)).with(newbie()).with(csrf())).andExpect(status().isCreated());
		this.mockMvc.perform(post(ACCEPT.formatted(token)).with(newbie()).with(csrf())).andExpect(status().isGone());
		String expired = invite("newbie@example.com");
		this.jdbcTemplate.update("update tb_circle_invitation set EXPIRES_DATETIME = '2000-01-01 00:00:00' where USED_DATETIME is null");
		this.entityManager.clear();
		this.mockMvc.perform(post(ACCEPT.formatted(expired)).with(newbie()).with(csrf())).andExpect(status().isGone());
	}

	@Test
	void answersAnotherAccountWithForbiddenAndKeepsTheInvitation() throws Exception {
		String token = invite("newbie@example.com");
		this.mockMvc.perform(post(ACCEPT.formatted(token)).with(editor()).with(csrf())).andExpect(status().isForbidden());
		this.mockMvc.perform(post(ACCEPT.formatted(token)).with(newbie()).with(csrf())).andExpect(status().isCreated());
	}

	@Test
	void answersAMemberWithConflictAndKeepsTheInvitation() throws Exception {
		String token = invite("editor@example.com");
		this.mockMvc.perform(post(ACCEPT.formatted(token)).with(editor()).with(csrf())).andExpect(status().isConflict());
		Integer unused = countOf("select count(*) from tb_circle_invitation where EMAIL = ? and USED_DATETIME is null",
				"editor@example.com");
		org.assertj.core.api.Assertions.assertThat(unused).isEqualTo(1);
	}

	@Test
	void answersAnUnknownTokenWithNotFound() throws Exception {
		this.mockMvc.perform(post(ACCEPT.formatted("no-such-token")).with(newbie()).with(csrf())).andExpect(status().isNotFound());
	}

	@Test
	void answersAnAnonymousAcceptWithUnauthorized() throws Exception {
		this.mockMvc.perform(post(ACCEPT.formatted("no-such-token")).with(csrf())).andExpect(status().isUnauthorized());
	}

}
