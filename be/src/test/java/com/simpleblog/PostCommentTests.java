package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
 * Inline comments of a circle post (be/apispec.yaml, Comments and updatePost). Post 10 is a draft of the EDITOR 102 linked to team-beta
 * (circle 2), with the Captain 101, the READER 103 (COMMENT) and 105 (COMMENT and EDIT), and the outsider 104. Each test runs in a
 * transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class PostCommentTests {

	private static final String COMMENTS = "/public/api/v1/post/draft-of-editor/comments";

	private static final String TITLE = "Draft of the editor";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void linkPostTenToTeamBeta() {
		this.jdbcTemplate.update("insert into tb_circle_post (POST_ID, CIRCLE_ID, LISTED_DATETIME, ALLOW_COEDIT) values (10, 2,"
				+ " '2026-12-02 00:00:00', false)");
		this.jdbcTemplate.update("update tb_post set status = 'private', version = 1 where id = 10");
		this.jdbcTemplate.update("insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE)"
				+ " values (90, 2, 103, 'CREW', 'READER', '', '2026-12-02 00:00:00')");
		this.jdbcTemplate.update("insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE)"
				+ " values (91, 2, 105, 'CREW', 'READER', 'EDIT', '2026-12-02 00:00:00')");
	}

	@Test
	void aSignedOutVisitorIsRefusedTheThreads() throws Exception {
		this.mockMvc.perform(get(COMMENTS)).andExpect(status().isUnauthorized());
	}

	@Test
	void anOutsiderIsNotFoundForTheThreads() throws Exception {
		this.mockMvc.perform(get(COMMENTS).with(signedIn(104))).andExpect(status().isNotFound());
	}

	@Test
	void aMemberWithCommentReadsAnEmptyThreadList() throws Exception {
		this.mockMvc.perform(get(COMMENTS).with(signedIn(103)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.threads").isEmpty());
	}

	@Test
	void aRootCommentLinksTheTextOfTheBodyAndKeepsTheVersion() throws Exception {
		this.mockMvc.perform(addComment(103, 1L, "body", "a first remark")).andExpect(status().isCreated())
			.andExpect(jsonPath("$.version").value(1))
			.andExpect(jsonPath("$.comment.anchorText").value("body"))
			.andExpect(jsonPath("$.comment.authorKind").value("USER"))
			.andExpect(jsonPath("$.comment.resolved").value(false));
		assertThat(contentOf(10)).startsWith("<a href=\"").contains("/comment/").endsWith("\">body</a> 10");
		assertThat(versionOf(10)).isEqualTo(1L);
	}

	@Test
	void aPostSavedBeforeVersionsIsCommentableAtVersionZero() throws Exception {
		this.jdbcTemplate.update("update tb_post set version = 0 where id = 10");
		this.mockMvc.perform(addComment(103, 0L, "body", "a remark on a migrated post")).andExpect(status().isCreated());
	}

	@Test
	void aTextThatIdentifiesNoPlaceIsAConflictAndNothingIsSaved() throws Exception {
		this.mockMvc.perform(addComment(103, 1L, "missing", "remark")).andExpect(status().isConflict())
			.andExpect(jsonPath("$.version").value(1));
		assertThat(commentCount()).isZero();
	}

	@Test
	void aStaleVersionIsAConflict() throws Exception {
		this.mockMvc.perform(addComment(103, 5L, "body", "remark")).andExpect(status().isConflict());
		assertThat(commentCount()).isZero();
	}

	@Test
	void aTooLongAnchorTextIsRefused() throws Exception {
		this.mockMvc.perform(addComment(103, 1L, "b".repeat(1001), "remark")).andExpect(status().isBadRequest());
	}

	@Test
	void aReplyIsAddedToTheRootAndAReplyToAReplyIsRefused() throws Exception {
		this.mockMvc.perform(addComment(103, 1L, "body", "a first remark")).andExpect(status().isCreated());
		long root = rootId();
		this.mockMvc.perform(reply(105, root, "an answer")).andExpect(status().isCreated())
			.andExpect(jsonPath("$.parentId").value(root))
			.andExpect(jsonPath("$.anchorUrl").doesNotExist());
		long answer = replyId();
		this.mockMvc.perform(reply(105, answer, "a reply to a reply")).andExpect(status().isBadRequest());
	}

	@Test
	void theAuthorOfThePostResolvesAThreadAndTheFilterFindsIt() throws Exception {
		this.mockMvc.perform(addComment(103, 1L, "body", "a first remark")).andExpect(status().isCreated());
		long root = rootId();
		this.mockMvc.perform(resolve(102, root, true)).andExpect(status().isOk()).andExpect(jsonPath("$.resolved").value(true));
		this.mockMvc.perform(get(COMMENTS + "?resolved=true").with(signedIn(103)))
			.andExpect(jsonPath("$.threads.length()").value(1));
		this.mockMvc.perform(get(COMMENTS + "?resolved=false").with(signedIn(103)))
			.andExpect(jsonPath("$.threads.length()").value(0));
	}

	@Test
	void theAuthorOfTheRootResolvesItButAnotherMemberDoesNot() throws Exception {
		this.mockMvc.perform(addComment(103, 1L, "body", "a first remark")).andExpect(status().isCreated());
		long root = rootId();
		this.mockMvc.perform(resolve(105, root, true)).andExpect(status().isForbidden());
		this.mockMvc.perform(resolve(103, root, true)).andExpect(status().isOk());
	}

	@Test
	void aMemberRemovedBeforeTheReplyIsNotFoundForIt() throws Exception {
		this.mockMvc.perform(addComment(103, 1L, "body", "a first remark")).andExpect(status().isCreated());
		long root = rootId();
		this.jdbcTemplate.update("insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE)"
				+ " values (92, 2, 106, 'CREW', 'READER', '', '2026-12-02 00:00:00')");
		this.jdbcTemplate.update("delete from tb_circle_member where id = 92");
		this.mockMvc.perform(reply(106, root, "too late")).andExpect(status().isNotFound());
	}

	@Test
	void aMemberRemovedBeforeTheResolveIsNotFoundForIt() throws Exception {
		this.mockMvc.perform(addComment(103, 1L, "body", "a first remark")).andExpect(status().isCreated());
		long root = rootId();
		this.jdbcTemplate.update("insert into tb_circle_member (ID, CIRCLE_ID, USER_ID, ROLE, PERMISSION_GROUP, PERMISSIONS, JOINED_DATE)"
				+ " values (92, 2, 106, 'CREW', 'READER', '', '2026-12-02 00:00:00')");
		this.jdbcTemplate.update("delete from tb_circle_member where id = 92");
		this.mockMvc.perform(resolve(106, root, true)).andExpect(status().isNotFound());
	}

	@Test
	void aReplyIdCannotBeResolved() throws Exception {
		this.mockMvc.perform(addComment(103, 1L, "body", "a first remark")).andExpect(status().isCreated());
		long root = rootId();
		this.mockMvc.perform(reply(105, root, "an answer")).andExpect(status().isCreated());
		this.mockMvc.perform(resolve(102, replyId(), true)).andExpect(status().isBadRequest());
	}

	@Test
	void aBodySaveWithoutTheLinkMakesTheCommentRestoredOrWholePost() throws Exception {
		this.mockMvc.perform(addComment(103, 1L, "body", "a first remark")).andExpect(status().isCreated());
		String linked = contentOf(10);
		this.mockMvc.perform(saveBody(102, linked.replaceAll("<a href=\"[^\"]*\">body</a>", "body"), 1L)).andExpect(status().isOk());
		this.mockMvc.perform(get(COMMENTS).with(signedIn(103))).andExpect(jsonPath("$.threads[0].comment.anchorUrl").isNotEmpty());
		this.mockMvc.perform(saveBody(102, "nothing left", 2L)).andExpect(status().isOk());
		this.mockMvc.perform(get(COMMENTS).with(signedIn(103)))
			.andExpect(jsonPath("$.threads[0].comment.anchorUrl").doesNotExist())
			.andExpect(jsonPath("$.threads[0].comment.anchorText").value("body"));
	}

	@Test
	void aCommentLinkLocatesItsPostAndThread() throws Exception {
		this.mockMvc.perform(addComment(103, 1L, "body", "a first remark")).andExpect(status().isCreated());
		this.mockMvc.perform(get("/public/api/v1/comments/" + anchorKey()).with(signedIn(105)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.postSlug").value("draft-of-editor"))
			.andExpect(jsonPath("$.threadId").value(rootId()));
	}

	@Test
	void anUnknownCommentLinkIsNotFoundAndAnOutsiderIsNotFoundForIt() throws Exception {
		this.mockMvc.perform(get("/public/api/v1/comments/no-such-key").with(signedIn(103))).andExpect(status().isNotFound());
		this.mockMvc.perform(addComment(103, 1L, "body", "a first remark")).andExpect(status().isCreated());
		this.mockMvc.perform(get("/public/api/v1/comments/" + anchorKey()).with(signedIn(104))).andExpect(status().isNotFound());
	}

	@Test
	void aSignedOutVisitorIsRefusedTheCommentLink() throws Exception {
		this.mockMvc.perform(get("/public/api/v1/comments/no-such-key")).andExpect(status().isUnauthorized());
	}

	@Test
	void mineMarksTheCommentsOfTheRequester() throws Exception {
		this.mockMvc.perform(addComment(103, 1L, "body", "a first remark")).andExpect(status().isCreated());
		this.mockMvc.perform(reply(105, rootId(), "an answer")).andExpect(status().isCreated())
			.andExpect(jsonPath("$.mine").value(true));
		this.mockMvc.perform(get(COMMENTS).with(signedIn(103)))
			.andExpect(jsonPath("$.threads[0].comment.mine").value(true))
			.andExpect(jsonPath("$.threads[0].replies[0].mine").value(false));
	}

	private String anchorKey() {
		return this.jdbcTemplate.queryForObject("select anchor_key from tb_post_inline_comment where parent_id is null", String.class);
	}

	private MockHttpServletRequestBuilder addComment(long userId, long version, String anchorText, String comment) {
		return post(COMMENTS).with(signedIn(userId)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
			.content("{\"version\": " + version + ", \"anchorText\": \"" + anchorText + "\", \"comment\": \"" + comment + "\"}");
	}

	private MockHttpServletRequestBuilder reply(long userId, long rootId, String comment) {
		return post(COMMENTS + "/" + rootId + "/replies").with(signedIn(userId)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
			.content("{\"comment\": \"" + comment + "\"}");
	}

	private MockHttpServletRequestBuilder resolve(long userId, long commentId, boolean resolved) {
		return put(COMMENTS + "/" + commentId).with(signedIn(userId)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
			.content("{\"resolved\": " + resolved + "}");
	}

	/** A save of post 10 by the author with the body as given; quotes in the body are escaped for the JSON. */
	private MockHttpServletRequestBuilder saveBody(long userId, String content, long version) {
		String escaped = content.replace("\\", "\\\\").replace("\"", "\\\"");
		return put("/public/api/v1/post/draft-of-editor").with(signedIn(userId)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
			.content("{\"title\": \"" + TITLE + "\", \"slug\": \"draft-of-editor\", \"content\": \"" + escaped + "\", \"version\": "
					+ version + "}");
	}

	private org.springframework.test.web.servlet.request.RequestPostProcessor signedIn(long userId) {
		return TestUsers.signedInWithId(userId + "@example.com", userId);
	}

	private long rootId() {
		return this.jdbcTemplate.queryForObject("select id from tb_post_inline_comment where post_id = 10 and parent_id is null", Long.class);
	}

	private long replyId() {
		return this.jdbcTemplate.queryForObject("select id from tb_post_inline_comment where post_id = 10 and parent_id is not null",
				Long.class);
	}

	private long commentCount() {
		return this.jdbcTemplate.queryForObject("select count(*) from tb_post_inline_comment", Long.class);
	}

	private long versionOf(long postId) {
		return this.jdbcTemplate.queryForObject("select version from tb_post where id = ?", Long.class, postId);
	}

	private String contentOf(long postId) {
		return this.jdbcTemplate.queryForObject("select content from tb_post where id = ?", String.class, postId);
	}

}
