package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.simpleblog.service.UserSettingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * list_post_comments and reply_post_comment over the H2 fixtures. Post 10 is linked to team-beta (circle 2): the READER 103 and 105
 * hold COMMENT, the outsider 104 does not. The post is published so the key's user can see it. Each test is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
@Sql(statements = "delete from tb_circle_audit_log")
class McpCommentToolsTests {

	private static final String NO_RIGHT = "The key's user has no comment right on this post.";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private UserSettingService settingService;

	private McpTestClient asUser(long userId) {
		return new McpTestClient(this.mockMvc, this.settingService.renewAccessKey(userId).mcpAccessKey());
	}

	@BeforeEach
	void linkAndPublishPostTen() {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 2,"
				+ " '2026-12-02 00:00:00', false)");
		this.jdbcTemplate.update("update tb_post set status = 'publish', version = 1, content = ? where id = 10", BODY);
		this.jdbcTemplate.update("insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE)"
				+ " values (90, 2, 103, 'CREW', 'READER', '', '2026-12-02 00:00:00')");
		this.jdbcTemplate.update("insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE)"
				+ " values (91, 2, 105, 'CREW', 'READER', 'EDIT', '2026-12-02 00:00:00')");
	}

	/** Two linked texts in the body, the second one's link first: the body order is b, a. A whole-post comment has no link. */
	private static final String BODY = "<a href=\"https://example.com/comment/keyb\">second</a> then"
			+ " <a href=\"https://example.com/comment/keya\">first</a>";

	private void comment(long id, long parentId, String key, String anchorText, String text, String createdDate, boolean resolved) {
		this.jdbcTemplate.update("insert into tb_post_inline_comment (ID, POST_ID, PARENT_ID, ANCHOR_KEY, ANCHOR_TEXT, AUTHOR_KIND,"
				+ " AUTHOR_ID, COMMENT, RESOLVED, CREATED_DATETIME) values (?, 10, ?, ?, ?, 'USER', 103, ?, ?, ?)",
				id, parentId == 0 ? null : parentId, key, anchorText, text, resolved, createdDate);
	}

	/** The root made first is on the whole post; the two linked roots are made after it, the one on keya first. */
	private void threads() {
		comment(901, 0, null, null, "about the whole post", "2026-12-02 09:00:00", false);
		comment(902, 0, "keya", "first", "about the first", "2026-12-02 10:00:00", false);
		comment(903, 0, "keyb", "second", "about the second", "2026-12-02 11:00:00", true);
	}

	@Test
	void listsTheThreadsInTheOrderOfTheirLinksInTheBodyAndTheWholePostLast() throws Exception {
		threads();
		asUser(103).call("list_post_comments", "{\"slug\": \"draft-of-editor\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.threads.length()").value(3))
			.andExpect(jsonPath("$.result.structuredContent.threads[0].comment.anchorText").value("second"))
			.andExpect(jsonPath("$.result.structuredContent.threads[1].comment.anchorText").value("first"))
			.andExpect(jsonPath("$.result.structuredContent.threads[2].comment.anchorText").doesNotExist());
	}

	@Test
	void resolvedKeepsOnlyTheThreadsInThatState() throws Exception {
		threads();
		asUser(103).call("list_post_comments", "{\"slug\": \"draft-of-editor\", \"resolved\": true}")
			.andExpect(jsonPath("$.result.structuredContent.threads.length()").value(1))
			.andExpect(jsonPath("$.result.structuredContent.threads[0].comment.anchorText").value("second"));
		asUser(103).call("list_post_comments", "{\"slug\": \"draft-of-editor\", \"resolved\": false}")
			.andExpect(jsonPath("$.result.structuredContent.threads.length()").value(2));
	}

	@Test
	void aPostTheKeysUserCannotSeeIsNotFound() throws Exception {
		this.jdbcTemplate.update("update tb_post set status = 'private' where id = 10");
		asUser(104).call("list_post_comments", "{\"slug\": \"draft-of-editor\"}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value("No published post with slug: draft-of-editor"));
	}

	@Test
	void aVisiblePostWithoutTheCommentRightIsRefusedWithTheRightText() throws Exception {
		asUser(104).call("list_post_comments", "{\"slug\": \"draft-of-editor\"}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(NO_RIGHT));
		asUser(104).call("reply_post_comment", "{\"slug\": \"draft-of-editor\", \"commentId\": 1, \"comment\": \"hi\"}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(NO_RIGHT));
	}

	@Test
	void aReplyThroughMcpIsAuditedWithTheKeyTailAndTheAgentAuthor() throws Exception {
		threads();
		String key = this.settingService.renewAccessKey(105).mcpAccessKey();
		new McpTestClient(this.mockMvc, key).call("reply_post_comment",
				"{\"slug\": \"draft-of-editor\", \"commentId\": 902, \"comment\": \"audited\"}")
			.andExpect(jsonPath("$.result.isError").value(false));
		this.mockMvc.perform(get("/public/api/v1/circles/team-beta/audit-logs")
				.with(TestUsers.signedInWithId("captain@example.com", 101)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.logs[0].action").value("COMMENT_REPLY"))
			.andExpect(jsonPath("$.logs[0].channel").value("MCP"))
			.andExpect(jsonPath("$.logs[0].actorKind").value("AGENT"))
			.andExpect(jsonPath("$.logs[0].actorId").value(105))
			.andExpect(jsonPath("$.logs[0].keyTail").value(key.substring(key.length() - 6)))
			.andExpect(jsonPath("$.logs[0].postId").value(10));
	}

	@Test
	void aReplyIsSavedAsAnAgentOnTheRootAndTheBodyDoesNotChange() throws Exception {
		threads();
		asUser(105).call("reply_post_comment", "{\"slug\": \"draft-of-editor\", \"commentId\": 902, \"comment\": \"an agent's answer\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.parentId").value(902))
			.andExpect(jsonPath("$.result.structuredContent.authorKind").value("AGENT"))
			.andExpect(jsonPath("$.result.structuredContent.comment").value("an agent's answer"));
		asUser(103).call("list_post_comments", "{\"slug\": \"draft-of-editor\"}")
			.andExpect(jsonPath("$.result.structuredContent.threads[1].replies[0].authorKind").value("AGENT"));
		assertThat(this.jdbcTemplate.queryForObject("select content from tb_post where id = 10", String.class)).isEqualTo(BODY);
	}

	@Test
	void aReplyToAReplyAndAnUnknownCommentAreRefused() throws Exception {
		threads();
		comment(904, 902, null, null, "a reply", "2026-12-02 12:00:00", false);
		asUser(105).call("reply_post_comment", "{\"slug\": \"draft-of-editor\", \"commentId\": 904, \"comment\": \"nested\"}")
			.andExpect(jsonPath("$.result.isError").value(true));
		asUser(105).call("reply_post_comment", "{\"slug\": \"draft-of-editor\", \"commentId\": 9999, \"comment\": \"lost\"}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value("No comment 9999 on this post."));
	}

	@Test
	void aMissingArgumentOrAWrongTypeIsInvalidParams() throws Exception {
		asUser(103).call("reply_post_comment", "{\"slug\": \"draft-of-editor\", \"comment\": \"no id\"}")
			.andExpect(jsonPath("$.error.code").value(-32602));
		asUser(103).call("list_post_comments", "{\"slug\": \"draft-of-editor\", \"resolved\": \"yes\"}")
			.andExpect(jsonPath("$.error.code").value(-32602));
	}

}
