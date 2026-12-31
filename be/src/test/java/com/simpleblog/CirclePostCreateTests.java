package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creating a post in a circle (architecture-for-circle #139, #140): a draft is linked and recorded with no circle, a private one is
 * published there at once and recorded in the circle. A refused creation (404, 403, 409) leaves no post row. Against H2 with
 * {@link CircleFixtures} and {@link CirclePostFixtures}; each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class CirclePostCreateTests {

	private static final String POSTS = "/public/api/v1/posts";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void aDraftInACircleIsLinkedAndItsCreationIsRecordedWithNoCircle() throws Exception {
		create(TestUsers.signedInWithId("captain@example.com", 101), "new-draft", "\"circleSlug\": \"team-alpha\"")
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("draft"));
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_circle_post where POST_ID = "
				+ "(select ID from tb_post where SLUG = 'new-draft')", Integer.class)).isOne();
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where CIRCLE_ID = 1"
				+ " and POST_ID = (select ID from tb_post where SLUG = 'new-draft')", Integer.class)).isZero();
	}

	@Test
	void aPrivatePostInACircleIsPublishedThereAtOnceAndRecordedInIt() throws Exception {
		create(TestUsers.signedInWithId("captain@example.com", 101), "new-private", "\"circleSlug\": \"team-alpha\", \"status\": \"private\"")
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("private"));
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_circle_audit_log where CIRCLE_ID = 1"
				+ " and ACTION = 'POST_PUBLISH'", Integer.class)).isOne();
	}

	@Test
	void aRefusedCreationLeavesNoPostRow() throws Exception {
		create(TestUsers.signedInWithId("captain@example.com", 101), "publish-in-circle",
				"\"circleSlug\": \"team-alpha\", \"status\": \"publish\"").andExpect(status().isConflict());
		create(TestUsers.signedInWithId("captain@example.com", 101), "private-no-circle", "\"status\": \"private\"")
			.andExpect(status().isConflict());
		create(TestUsers.signedInWithId("captain@example.com", 101), "unknown-circle", "\"circleSlug\": \"no-such-team\"")
			.andExpect(status().isNotFound());
		create(TestUsers.signedInWithId("outsider@example.com", 104), "outsider-circle", "\"circleSlug\": \"team-alpha\"")
			.andExpect(status().isNotFound());
		create(TestUsers.signedInWithId("reader@example.com", 103), "reader-circle", "\"circleSlug\": \"team-alpha\"")
			.andExpect(status().isForbidden());
		for (String slug : new String[] { "publish-in-circle", "private-no-circle", "unknown-circle", "outsider-circle",
				"reader-circle" }) {
			assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_post where SLUG = ?", Integer.class, slug)).isZero();
		}
	}

	private ResultActions create(OidcLoginRequestPostProcessor user,
			String slug, String extra) throws Exception {
		return this.mockMvc.perform(builder(user, slug, extra));
	}

	private static MockHttpServletRequestBuilder builder(OidcLoginRequestPostProcessor user,
			String slug, String extra) {
		return post("/public/api/v1/post").with(user).with(csrf()).contentType(MediaType.APPLICATION_JSON)
			.content("{\"title\": \"New\", \"slug\": \"" + slug + "\", \"content\": \"body\", " + extra + "}");
	}

}
