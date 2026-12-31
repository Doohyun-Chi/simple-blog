package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Co-editing of a post linked to a circle (be/apispec.yaml, updatePost and setCircleCoedit). Post 10 is a draft of the EDITOR 102 and is
 * linked to team-beta (circle 2); the Captain 101, a READER 103 with no EDIT, a READER 105 who holds EDIT through an extra permission, and
 * the outsider 104 are the other requesters. Each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class CircleCoeditTests {

	private static final String POST = "/public/api/v1/post/draft-of-editor";

	private static final String COEDIT = "/public/api/v1/circles/team-beta/posts/10";

	private static final String TITLE = "Draft of the editor";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void linkPostTenToTeamBeta() {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 2,"
				+ " '2026-12-02 00:00:00', false)");
		this.jdbcTemplate.update("update tb_post set status = 'private' where id = 10");
		this.jdbcTemplate.update("insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE)"
				+ " values (90, 2, 103, 'CREW', 'READER', '', '2026-12-02 00:00:00')");
		this.jdbcTemplate.update("insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE)"
				+ " values (91, 2, 105, 'CREW', 'READER', 'EDIT', '2026-12-02 00:00:00')");
	}

	@Test
	void theAuthorEditsTheBodyAndCanManageIt() throws Exception {
		this.mockMvc.perform(saveAs(102, TITLE, "new body", 0L)).andExpect(status().isOk());
		this.mockMvc.perform(get(POST).with(TestUsers.signedInWithId("editor@example.com", 102)))
			.andExpect(jsonPath("$.canEditBody").value(true))
			.andExpect(jsonPath("$.canManage").value(true));
	}

	@Test
	void aCoEditorWithoutTheCircleSettingIsRefusedTheBody() throws Exception {
		this.mockMvc.perform(saveAs(105, TITLE, "new body", 0L)).andExpect(status().isForbidden());
		assertThat(contentOf(10)).isEqualTo("body 10");
	}

	@Test
	void aCoEditorWithTheSettingEditsTheBodyButNotTheTitle() throws Exception {
		setCoedit(true);
		this.mockMvc.perform(saveAs(105, TITLE, "edited by a co-editor", 0L)).andExpect(status().isOk());
		assertThat(contentOf(10)).isEqualTo("edited by a co-editor");
		this.mockMvc.perform(saveAs(105, "Changed title", "again", 1L)).andExpect(status().isForbidden());
		assertThat(titleOf(10)).isEqualTo(TITLE);
	}

	@Test
	void aCoEditorOfOneLinkedCircleEditsTheBodyWhileThePostIsLinkedToAnother() throws Exception {
		setCoedit(true);
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 1,"
				+ " '2026-12-02 00:00:00', false)");
		this.mockMvc.perform(saveAs(105, TITLE, "edited across two circles", 0L)).andExpect(status().isOk());
		assertThat(contentOf(10)).isEqualTo("edited across two circles");
	}

	@Test
	void theBodyCarriesTheCoeditOfTheOnlyLink() throws Exception {
		setCoedit(true);
		this.mockMvc.perform(get(POST).with(TestUsers.signedInWithId("editor@example.com", 102)))
			.andExpect(jsonPath("$.allowCoedit").value(true))
			.andExpect(jsonPath("$.circleSlug").value("team-beta"));
	}

	@Test
	void theBodyCarriesFalseWhenTheOnlyLinkDisallowsCoedit() throws Exception {
		this.mockMvc.perform(get(POST).with(TestUsers.signedInWithId("editor@example.com", 102)))
			.andExpect(jsonPath("$.allowCoedit").value(false))
			.andExpect(jsonPath("$.circleSlug").value("team-beta"));
	}

	@Test
	void theBodyHasNoCoeditWhenLinkedToSeveralCircles() throws Exception {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 1,"
				+ " '2026-12-02 00:00:00', false)");
		this.mockMvc.perform(get(POST).with(TestUsers.signedInWithId("editor@example.com", 102)))
			.andExpect(jsonPath("$.allowCoedit").doesNotExist())
			.andExpect(jsonPath("$.circleSlug").doesNotExist());
	}

	@Test
	void theBodyHasNoCoeditWhenUnlinked() throws Exception {
		this.jdbcTemplate.update("delete from tb_circle_post where post_id = 10");
		this.mockMvc.perform(get(POST).with(TestUsers.signedInWithId("editor@example.com", 102)))
			.andExpect(jsonPath("$.allowCoedit").doesNotExist())
			.andExpect(jsonPath("$.circleSlug").doesNotExist());
	}

	@Test
	void aMemberWithoutEditIsRefusedTheBodyEvenWithTheSetting() throws Exception {
		setCoedit(true);
		this.mockMvc.perform(saveAs(103, TITLE, "new body", 0L)).andExpect(status().isForbidden());
		assertThat(contentOf(10)).isEqualTo("body 10");
	}

	@Test
	void theCaptainManagesTheTitleAndIsRecordedAsTheSaver() throws Exception {
		this.mockMvc.perform(saveAs(101, "Changed by the captain", "body 10", 0L)).andExpect(status().isOk());
		assertThat(titleOf(10)).isEqualTo("Changed by the captain");
		Long saver = this.jdbcTemplate.queryForObject("select modified_user_id from tb_post where id = 10", Long.class);
		assertThat(saver).isEqualTo(101L);
	}

	@Test
	void theCaptainCannotSetTheCoeditOfAPostByAnother() throws Exception {
		this.mockMvc.perform(coeditAs(101, true)).andExpect(status().isForbidden());
	}

	@Test
	void theAuthorSetsTheCoeditAndTheAnswerIsTheNewSetting() throws Exception {
		this.mockMvc.perform(coeditAs(102, true))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.postId").value(10))
			.andExpect(jsonPath("$.allowCoedit").value(true));
	}

	@Test
	void anOutsiderIsNotFoundForTheCoedit() throws Exception {
		this.mockMvc.perform(coeditAs(104, true)).andExpect(status().isNotFound());
	}

	@Test
	void aPostNotListedInTheCircleIsNotFoundForTheCoedit() throws Exception {
		this.mockMvc.perform(put("/public/api/v1/circles/team-beta/posts/13")
				.with(TestUsers.signedInWithId("captain@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"allowCoedit\": true}"))
			.andExpect(status().isNotFound());
	}

	@Test
	void theCoeditNeedsAllowCoedit() throws Exception {
		this.mockMvc.perform(put(COEDIT).with(TestUsers.signedInWithId("editor@example.com", 102)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void aRemovedMemberIsRefusedTheBody() throws Exception {
		setCoedit(true);
		this.jdbcTemplate.update("insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE)"
				+ " values (92, 2, 106, 'CREW', 'READER', 'EDIT', '2026-12-02 00:00:00')");
		this.jdbcTemplate.update("delete from tb_circle_member where id = 92");
		this.mockMvc.perform(saveAs(106, TITLE, "new body", 0L)).andExpect(status().isForbidden());
	}

	private void setCoedit(boolean allow) {
		this.jdbcTemplate.update("update tb_circle_post set allow_coedit = ? where post_id = 10", allow);
	}

	/** A save of post 10 by the user with this id, carrying the title, the content and the version. */
	private MockHttpServletRequestBuilder saveAs(long userId, String title, String content, long version) {
		return put(POST).with(TestUsers.signedInWithId(userId + "@example.com", userId)).with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"title\": \"" + title + "\", \"slug\": \"draft-of-editor\", \"content\": \"" + content + "\", \"version\": "
					+ version + "}");
	}

	private MockHttpServletRequestBuilder coeditAs(long userId, boolean allow) {
		return put(COEDIT).with(TestUsers.signedInWithId(userId + "@example.com", userId)).with(csrf())
			.contentType(MediaType.APPLICATION_JSON).content("{\"allowCoedit\": " + allow + "}");
	}

	private String titleOf(long postId) {
		return this.jdbcTemplate.queryForObject("select title from tb_post where id = ?", String.class, postId);
	}

	private String contentOf(long postId) {
		return this.jdbcTemplate.queryForObject("select content from tb_post where id = ?", String.class, postId);
	}

}
