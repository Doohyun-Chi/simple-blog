package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.simpleblog.component.CircleInvitationMailer;
import com.simpleblog.dto.CircleInvitationMail;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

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
 * The actions of the audit log that the other audit tests do not reach (architecture-for-circle #112, #117): an invitation, its
 * acceptance, a direct add, a circle update, a co-editing change, a comment and its resolve, a post created and a post published.
 * Team alpha is circle 1 and team beta is circle 2, as in {@link CircleAuditTests}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
// the reads of a post are written in a transaction of their own and stay after the test: clear them before each test
@Sql(statements = "delete from tb_circle_audit_log")
class CircleAuditActionTests {

	private static final String ALPHA = "/public/api/v1/circles/team-alpha";

	private static final String BETA = "/public/api/v1/circles/team-beta";

	private static final String MEMBERS = ALPHA + "/members";

	private static final String INVITATIONS = ALPHA + "/invitations";

	private static final String ACCEPT = "/public/api/v1/circle-invitations/%s/membership";

	private static final String COMMENTS = "/public/api/v1/post/draft-of-editor/comments";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@MockitoBean
	private CircleInvitationMailer mailer;

	private static OidcLoginRequestPostProcessor as(String email, long userId) {
		return TestUsers.signedInWithId(email, userId);
	}

	@Test
	void aDirectAddOfAUserIsMemberJoinOfThatUser() throws Exception {
		this.mockMvc.perform(post(MEMBERS).with(as("captain@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"userId\": 105}"))
			.andExpect(status().isCreated());
		this.mockMvc.perform(get(ALPHA + "/audit-logs").with(as("captain@example.com", 101)))
			.andExpect(jsonPath("$.logs[0].action").value("MEMBER_JOIN"))
			.andExpect(jsonPath("$.logs[0].actorId").value(101))
			.andExpect(jsonPath("$.logs[0].targetId").value(105));
	}

	@Test
	void anInvitationIsMemberInviteAndItsAcceptanceIsMemberJoinOfTheJoiner() throws Exception {
		this.mockMvc.perform(post(INVITATIONS).with(as("captain@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"emails\": [\"newbie@example.com\"]}"))
			.andExpect(status().isCreated());
		ArgumentCaptor<CircleInvitationMail> captor = ArgumentCaptor.forClass(CircleInvitationMail.class);
		verify(this.mailer, atLeastOnce()).send(captor.capture());
		this.mockMvc.perform(post(String.format(ACCEPT, captor.getValue().token())).with(as("newbie@example.com", 105)).with(csrf()))
			.andExpect(status().isCreated());
		this.mockMvc.perform(get(ALPHA + "/audit-logs").with(as("captain@example.com", 101)))
			.andExpect(jsonPath("$.logs[0].action").value("MEMBER_JOIN"))
			.andExpect(jsonPath("$.logs[0].actorId").value(105))
			.andExpect(jsonPath("$.logs[1].action").value("MEMBER_INVITE"))
			.andExpect(jsonPath("$.logs[1].actorId").value(101));
	}

	@Test
	void aCircleUpdateIsCircleUpdate() throws Exception {
		this.mockMvc.perform(put(ALPHA).with(as("captain@example.com", 101)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Team Alpha Two\", \"desc\": \"\", \"allowCoedit\": true}"))
			.andExpect(status().isOk());
		this.mockMvc.perform(get(ALPHA + "/audit-logs").with(as("captain@example.com", 101)))
			.andExpect(jsonPath("$.logs[?(@.action == 'CIRCLE_UPDATE')].actorId").value(org.hamcrest.Matchers.contains(101)))
			.andExpect(jsonPath("$.logs[?(@.action == 'CIRCLE_UPDATE')].targetId").value(org.hamcrest.Matchers.contains((Object) null)));
	}

	@Test
	void aCoeditChangeIsCoeditChangeWithThePostInEachLinkedCircleAndNoCircleUpdate() throws Exception {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 2,"
				+ " '2026-12-02 00:00:00', false)");
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 1,"
				+ " '2026-12-02 00:00:00', false)");
		this.mockMvc.perform(put(BETA + "/posts/10").with(as("editor@example.com", 102)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"allowCoedit\": true}"))
			.andExpect(status().isOk());
		this.mockMvc.perform(get(BETA + "/audit-logs").with(as("captain@example.com", 101)))
			.andExpect(jsonPath("$.logs[0].action").value("COEDIT_CHANGE"))
			.andExpect(jsonPath("$.logs[0].actorId").value(102))
			.andExpect(jsonPath("$.logs[0].postId").value(10));
		Integer rows = this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where ACTION = 'COEDIT_CHANGE'"
				+ " and POST_ID = 10", Integer.class);
		assertThat(rows).isEqualTo(2);
		assertThat(circleUpdateRows()).isZero();
	}

	/** A change of only the default co-editing of the circle is CIRCLE_COEDIT_DEFAULT, with the circle as target and no post. */
	@Test
	void aChangeOfOnlyTheCircleDefaultCoeditIsCircleCoeditDefault() throws Exception {
		this.mockMvc.perform(put(ALPHA).with(as("captain@example.com", 101)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"Team Alpha\", \"desc\": \"the first team\", \"allowCoedit\": true}"))
			.andExpect(status().isOk());
		assertThat(circleUpdateRows()).isZero();
		this.mockMvc.perform(get(ALPHA + "/audit-logs").with(as("captain@example.com", 101)))
			.andExpect(jsonPath("$.logs[0].action").value("CIRCLE_COEDIT_DEFAULT"))
			.andExpect(jsonPath("$.logs[0].actorId").value(101))
			.andExpect(jsonPath("$.logs[0].postId").doesNotExist());
	}

	private Integer circleUpdateRows() {
		return this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where ACTION = 'CIRCLE_UPDATE'", Integer.class);
	}

	@Test
	void aCommentAndItsResolveAreCommentCreateAndCommentResolve() throws Exception {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 2,"
				+ " '2026-12-02 00:00:00', false)");
		this.jdbcTemplate.update("update tb_post set status = 'private', version = 1 where id = 10");
		this.jdbcTemplate.update("insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE)"
				+ " values (90, 2, 103, 'CREW', 'READER', '', '2026-12-02 00:00:00')");
		this.mockMvc.perform(post(COMMENTS).with(as("reader@example.com", 103)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"version\": 1, \"anchorText\": \"body\", \"comment\": \"a remark\"}"))
			.andExpect(status().isCreated());
		Long commentId = this.jdbcTemplate.queryForObject("select max(ID) from tb_post_inline_comment", Long.class);
		this.mockMvc.perform(put(COMMENTS + "/" + commentId).with(as("editor@example.com", 102)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"resolved\": true}"))
			.andExpect(status().isOk());
		this.mockMvc.perform(get(BETA + "/audit-logs").with(as("captain@example.com", 101)))
			.andExpect(jsonPath("$.logs[0].action").value("COMMENT_RESOLVE"))
			.andExpect(jsonPath("$.logs[0].actorId").value(102))
			.andExpect(jsonPath("$.logs[1].action").value("COMMENT_CREATE"))
			.andExpect(jsonPath("$.logs[1].actorId").value(103))
			.andExpect(jsonPath("$.logs[1].postId").value(10))
			.andExpect(jsonPath("$.logs[1].targetId").value(commentId));
	}

	@Test
	void aNewPostIsPostCreateWithoutCircleUntilItIsLinked() throws Exception {
		this.mockMvc.perform(post("/public/api/v1/post").with(as("captain@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"title\": \"New\", \"slug\": \"new-one\", \"content\": \"Hello\"}"))
			.andExpect(status().isCreated());
		Integer rows = this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where ACTION = 'POST_CREATE'"
				+ " and CIRCLE_ID is null and ACTOR_ID = 101", Integer.class);
		assertThat(rows).isEqualTo(1);
	}

	/**
	 * A listed post cannot change its status through an update (the circle decides that), so a publish is of an unlisted draft: its row
	 * carries no circle, as the post is listed in none.
	 */
	@Test
	void aDraftPublishedWhileUnlistedIsPostPublishWithoutACircle() throws Exception {
		this.mockMvc.perform(put("/public/api/v1/post/draft-of-captain").with(as("captain@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\": \"Draft of the captain\", \"slug\": \"draft-of-captain\", \"content\": \"ready\","
						+ " \"version\": 0, \"status\": \"publish\"}"))
			.andExpect(status().isOk());
		Integer rows = this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where ACTION = 'POST_PUBLISH'"
				+ " and CIRCLE_ID is null and POST_ID = 13", Integer.class);
		assertThat(rows).isEqualTo(1);
	}

	/**
	 * A post listed in a circle is never published: the circle keeps it private, and an update that carries a status is refused. So a
	 * publish of a linked post writes no row, and the only publish is of an unlisted draft (see the test above).
	 */
	@Test
	void aListedPostCannotBePublishedSoNoPublishRowIsWritten() throws Exception {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (13, 1,"
				+ " '2026-12-02 00:00:00', false)");
		this.mockMvc.perform(put("/public/api/v1/post/draft-of-captain").with(as("captain@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\": \"Draft of the captain\", \"slug\": \"draft-of-captain\", \"content\": \"ready\","
						+ " \"version\": 0, \"status\": \"publish\"}"))
			.andExpect(status().isConflict());
		Integer rows = this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where ACTION = 'POST_PUBLISH'"
				+ " and POST_ID = 13", Integer.class);
		assertThat(rows).isZero();
	}

	/** A post unlinked from its only circle is a draft, and its publish afterwards is a POST_PUBLISH with no circle. */
	@Test
	void aPostPublishedAfterItsUnlinkIsPostPublishWithoutACircle() throws Exception {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (13, 1,"
				+ " '2026-12-02 00:00:00', false)");
		this.mockMvc.perform(delete(ALPHA + "/posts/13").with(as("captain@example.com", 101)).with(csrf()))
			.andExpect(status().isNoContent());
		this.mockMvc.perform(put("/public/api/v1/post/draft-of-captain").with(as("captain@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\": \"Draft of the captain\", \"slug\": \"draft-of-captain\", \"content\": \"ready\","
						+ " \"version\": 0, \"status\": \"publish\"}"))
			.andExpect(status().isOk());
		Integer unlinks = this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where ACTION = 'POST_UNLINK'"
				+ " and CIRCLE_ID = 1 and POST_ID = 13", Integer.class);
		Integer publishes = this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where ACTION = 'POST_PUBLISH'"
				+ " and CIRCLE_ID is null and POST_ID = 13", Integer.class);
		assertThat(unlinks).isEqualTo(1);
		assertThat(publishes).isEqualTo(1);
	}

}
