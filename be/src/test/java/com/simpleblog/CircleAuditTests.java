package com.simpleblog;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * The audit log of a circle (architecture-for-circle #111~#115): the rows the changes write, the Captain-only read and its filters and
 * paging, against H2 with {@link CircleFixtures} and {@link CirclePostFixtures}. Team alpha is circle 1 and team beta is circle 2.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
// the reads of a post are written in a transaction of their own and stay after the test: clear them before each test
@Sql(statements = "delete from tb_circle_audit_log")
class CircleAuditTests {

	private static final String ALPHA = "/public/api/v1/circles/team-alpha";

	private static final String LOGS = ALPHA + "/audit-logs";

	private static final String MEMBERS = ALPHA + "/members";

	private static final String POSTS = ALPHA + "/posts";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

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

	@Test
	void aCaptainReadsWhoWhatAndWhenOfAChange() throws Exception {
		this.mockMvc.perform(delete(MEMBERS + "/103").with(captain()).with(csrf())).andExpect(status().isNoContent());
		this.mockMvc.perform(get(LOGS).with(captain()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.logs[0].action").value("MEMBER_REMOVE"))
			.andExpect(jsonPath("$.logs[0].circleId").value(1))
			.andExpect(jsonPath("$.logs[0].actorId").value(101))
			.andExpect(jsonPath("$.logs[0].actorKind").value("USER"))
			.andExpect(jsonPath("$.logs[0].channel").value("WEB"))
			.andExpect(jsonPath("$.logs[0].keyTail").doesNotExist())
			.andExpect(jsonPath("$.logs[0].targetId").value(103))
			.andExpect(jsonPath("$.logs[0].createdDate").exists());
	}

	@Test
	void theLogIsCaptainOnlyAndANonMemberFindsNoCircle() throws Exception {
		this.mockMvc.perform(get(LOGS).with(editor())).andExpect(status().isForbidden());
		this.mockMvc.perform(get(LOGS).with(reader())).andExpect(status().isForbidden());
		this.mockMvc.perform(get(LOGS).with(outsider())).andExpect(status().isNotFound());
		this.mockMvc.perform(get(LOGS)).andExpect(status().isUnauthorized());
	}

	@Test
	void aRefusedChangeWritesNoRow() throws Exception {
		this.mockMvc.perform(delete(MEMBERS + "/101").with(captain()).with(csrf())).andExpect(status().isConflict());
		this.mockMvc.perform(get(LOGS).with(captain()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.logs.length()").value(0));
	}

	@Test
	void aCaptainAppointmentIsRoleChangeAndItsGroupIsPermissionChange() throws Exception {
		this.mockMvc.perform(put(MEMBERS + "/102").with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"role\": \"CAPTAIN\", \"permissionGroup\": \"ALL\", \"permissions\": []}"))
			.andExpect(status().isOk());
		this.mockMvc.perform(get(LOGS).with(captain()))
			.andExpect(jsonPath("$.logs.length()").value(2))
			.andExpect(jsonPath("$.logs[0].action").value("PERMISSION_CHANGE"))
			.andExpect(jsonPath("$.logs[1].action").value("ROLE_CHANGE"))
			.andExpect(jsonPath("$.logs[1].targetId").value(102));
	}

	@Test
	void aLinkAndAnUnlinkOfAPostAreRecordedWithThePost() throws Exception {
		this.mockMvc.perform(post(POSTS).with(captain()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"postId\": 13}"))
			.andExpect(status().isCreated());
		this.mockMvc.perform(delete(POSTS + "/13").with(captain()).with(csrf())).andExpect(status().isNoContent());
		this.mockMvc.perform(get(LOGS).with(captain()))
			.andExpect(jsonPath("$.logs.length()").value(2))
			.andExpect(jsonPath("$.logs[0].action").value("POST_UNLINK"))
			.andExpect(jsonPath("$.logs[0].postId").value(13))
			.andExpect(jsonPath("$.logs[1].action").value("POST_LINK"));
	}

	@Test
	void theFiltersKeepTheDaysAndTheActionAndThePagingIsNewestFirst() throws Exception {
		insertRow("2026-12-01 10:00:00", "POST_UPDATE");
		insertRow("2026-12-02 23:59:59", "POST_UPDATE");
		insertRow("2026-12-03 00:00:00", "COEDIT_CHANGE");
		this.mockMvc.perform(get(LOGS + "?from=2026-12-02&to=2026-12-02").with(captain()))
			.andExpect(jsonPath("$.logs.length()").value(1))
			.andExpect(jsonPath("$.logs[0].createdDate").value("2026-12-02T23:59:59"));
		this.mockMvc.perform(get(LOGS + "?action=POST_UPDATE").with(captain()))
			.andExpect(jsonPath("$.logs.length()").value(2));
		this.mockMvc.perform(get(LOGS + "?limit=1&offset=1").with(captain()))
			.andExpect(jsonPath("$.logs[0].createdDate").value("2026-12-02T23:59:59"));
	}

	@Test
	void aBadRangeOrPagingOrActionIsRefused() throws Exception {
		this.mockMvc.perform(get(LOGS + "?from=2026-12-03&to=2026-12-02").with(captain())).andExpect(status().isBadRequest());
		this.mockMvc.perform(get(LOGS + "?limit=0").with(captain())).andExpect(status().isBadRequest());
		this.mockMvc.perform(get(LOGS + "?limit=101").with(captain())).andExpect(status().isBadRequest());
		this.mockMvc.perform(get(LOGS + "?offset=-1").with(captain())).andExpect(status().isBadRequest());
		this.mockMvc.perform(get(LOGS + "?action=NOPE").with(captain())).andExpect(status().isBadRequest());
		this.mockMvc.perform(get(LOGS + "?from=not-a-date").with(captain())).andExpect(status().isBadRequest());
	}

	@Test
	void aPostReadUpdateAndDeleteAreRecordedInTheCircleItIsLinkedTo() throws Exception {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (13, 1,"
				+ " '2026-12-02 00:00:00', false)");
		this.mockMvc.perform(get("/public/api/v1/post/draft-of-captain").with(captain())).andExpect(status().isOk());
		this.mockMvc.perform(put("/public/api/v1/post/draft-of-captain").with(captain()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\": \"Draft of the captain\", \"slug\": \"draft-of-captain\", \"content\": \"edited\","
						+ " \"version\": 0}"))
			.andExpect(status().isOk());
		this.mockMvc.perform(delete("/public/api/v1/post/draft-of-captain").with(captain()).with(csrf()))
			.andExpect(status().isNoContent());
		this.mockMvc.perform(get(LOGS).with(captain()))
			.andExpect(jsonPath("$.logs.length()").value(3))
			.andExpect(jsonPath("$.logs[0].action").value("POST_DELETE"))
			.andExpect(jsonPath("$.logs[1].action").value("POST_UPDATE"))
			.andExpect(jsonPath("$.logs[2].action").value("POST_READ"))
			.andExpect(jsonPath("$.logs[2].postId").value(13));
	}

	@Test
	void aPublicUnlinkedPostReadIsNotRecorded() throws Exception {
		this.mockMvc.perform(get("/public/api/v1/post/published-of-editor").with(captain())).andExpect(status().isOk());
		this.mockMvc.perform(get(LOGS).with(captain()))
			.andExpect(jsonPath("$.logs.length()").value(0));
	}

	@Test
	void aCircleItCreatesStartsWithItsCreationRow() throws Exception {
		this.mockMvc.perform(post("/public/api/v1/circles").with(outsider()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"slug\": \"new-team\", \"name\": \"New Team\", \"desc\": \"new\", \"allowCoedit\": false}"))
			.andExpect(status().isCreated());
		this.mockMvc.perform(get("/public/api/v1/circles/new-team/audit-logs").with(outsider()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.logs[0].action").value("CIRCLE_CREATE"))
			.andExpect(jsonPath("$.logs[0].actorId").value(104))
			.andExpect(jsonPath("$.logs[0].targetId").doesNotExist());
	}

	private void insertRow(String createdAt, String action) {
		this.jdbcTemplate.update("insert into tb_circle_audit_log (CIRCLE_ID, POST_ID, ACTOR_ID, ACTOR_KIND, KEY_TAIL, CHANNEL, ACTION,"
				+ " TARGET_ID, DETAIL, CREATED_DATETIME) values (1, null, 101, 'USER', null, 'WEB', ?, null, null, ?)", action, createdAt);
	}

}
