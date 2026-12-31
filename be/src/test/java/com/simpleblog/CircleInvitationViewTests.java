package com.simpleblog;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.simpleblog.component.CircleInvitationTokens;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * The landing page's look at an invitation: the states of the requester, the order of the checks, and that the look never uses up the
 * token or shows the invited address. Transactional, so the writes of each test are rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = CircleFixtures.SQL)
class CircleInvitationViewTests {

	private static final String TOKEN = "view-token-1";

	private static final String VIEW = "/public/api/v1/circle-invitations/" + TOKEN;

	private static final String INVITED = "outsider@example.com";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	/** A pending invitation of the outsider to team-alpha (circle 1), expiring in 2027, or used when {@code used} is set. */
	private void invitation(String token, String expires, boolean used) {
		this.jdbcTemplate.update("insert into tb_circle_invitation (CIRCLE_ID, EMAIL, TOKEN_HASH, INVITER_USER_ID, EXPIRES_DATETIME, "
				+ "USED_DATETIME, CREATED_DATETIME) values (1, ?, ?, 101, ?, ?, '2026-12-31 00:00:00')",
				INVITED, CircleInvitationTokens.hashOf(token), expires, used ? "2026-12-31 01:00:00" : null);
	}

	@Test
	void aVisitorWithoutASessionIsOpenAndSeesNoAddressAndNoSlug() throws Exception {
		invitation(TOKEN, "2027-01-30 00:00:00", false);
		this.mockMvc.perform(get(VIEW))
			.andExpect(status().isOk())
			.andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
			.andExpect(jsonPath("$.viewerState").value("open"))
			.andExpect(jsonPath("$.circleSlug").doesNotExist())
			.andExpect(jsonPath("$.expiresDate").exists())
			.andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(INVITED))));
	}

	@Test
	void aSignedInAccountOfTheInvitedAddressIsOpenWhateverItsCase() throws Exception {
		invitation(TOKEN, "2027-01-30 00:00:00", false);
		this.mockMvc.perform(get(VIEW).with(TestUsers.signedInWithId("OUTSIDER@example.com", 104)))
			.andExpect(jsonPath("$.viewerState").value("open"));
	}

	@Test
	void anotherSignedInAccountIsWrongAccount() throws Exception {
		invitation(TOKEN, "2027-01-30 00:00:00", false);
		this.mockMvc.perform(get(VIEW).with(TestUsers.signedInWithId("newbie@example.com", 105)))
			.andExpect(jsonPath("$.viewerState").value("wrongAccount"));
	}

	@Test
	void aMemberIsAnsweredWithTheCircleEvenWhenTheTokenIsUsed() throws Exception {
		invitation(TOKEN, "2027-01-30 00:00:00", true);
		this.mockMvc.perform(get(VIEW).with(TestUsers.signedInWithId("editor@example.com", 102)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.viewerState").value("member"))
			.andExpect(jsonPath("$.circleSlug").value("team-alpha"));
	}

	@Test
	void anUnknownTokenIsNotFound() throws Exception {
		this.mockMvc.perform(get("/public/api/v1/circle-invitations/no-such-token")).andExpect(status().isNotFound());
	}

	@Test
	void aUsedInvitationIsGone() throws Exception {
		invitation(TOKEN, "2027-01-30 00:00:00", true);
		this.mockMvc.perform(get(VIEW)).andExpect(status().isGone());
	}

	@Test
	void anExpiredInvitationIsGone() throws Exception {
		invitation(TOKEN, "2026-01-01 00:00:00", false);
		this.mockMvc.perform(get(VIEW)).andExpect(status().isGone());
	}

	@Test
	void theLookDoesNotUseUpTheToken() throws Exception {
		invitation(TOKEN, "2027-01-30 00:00:00", false);
		this.mockMvc.perform(get(VIEW)).andExpect(status().isOk());
		Integer pending = this.jdbcTemplate.queryForObject(
				"select count(*) from tb_circle_invitation where USED_DATETIME is null", Integer.class);
		org.assertj.core.api.Assertions.assertThat(pending).isEqualTo(1);
	}

	@Test
	void aCircleWithoutADescriptionLeavesItOut() throws Exception {
		invitation(TOKEN, "2027-01-30 00:00:00", false);
		this.jdbcTemplate.update("update tb_circle set DESCRIPTION = null where ID = 1");
		this.mockMvc.perform(get(VIEW))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.circleDescription").doesNotExist());
	}

}
