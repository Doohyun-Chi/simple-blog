package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import com.jayway.jsonpath.JsonPath;
import com.simpleblog.dto.SocialRequest;
import com.simpleblog.entity.SocialAction;
import com.simpleblog.service.PostSocialService;
import com.simpleblog.service.SocialConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * GET, POST and DELETE /public/api/v1/post/{slug}/like against H2 with the queue in memory. The consumer thread does not run
 * in tests; {@link #consume()} applies what was queued, as the consumer would.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = """
		insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME) values
		(1, 'Liked', 'one', 'liked', 'post', 'publish', 101, '2026-11-01 00:00:00', '2026-11-01 00:00:00'),
		(2, 'My draft', 'two', 'my-draft', 'post', 'draft', 101, '2026-11-02 00:00:00', '2026-11-02 00:00:00'),
		(3, 'About', 'three', 'about', 'page', 'publish', 101, '2026-11-03 00:00:00', '2026-11-03 00:00:00');
		""")
class PostLikeControllerTests {

	private static final String LIKE = "/public/api/v1/post/{slug}/like";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private SocialConsumer consumer;

	@Autowired
	private PostSocialService socialService;

	private static OidcLoginRequestPostProcessor me() {
		return TestUsers.signedInWithId("me@example.com", 101);
	}

	private static OidcLoginRequestPostProcessor other() {
		return TestUsers.signedInWithId("other@example.com", 202);
	}

	/** Asks for the request as the user and answers the issued key. */
	private String ask(MockHttpServletRequestBuilder request, OidcLoginRequestPostProcessor user) throws Exception {
		String body = this.mockMvc.perform(request.with(user).with(csrf()))
			.andExpect(status().isAccepted())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(body, "$.issuedKey");
	}

	private void consume() {
		while (this.consumer.consumeOnce() > 0) {
			// until the queue is empty
		}
	}

	private Integer count() {
		return this.jdbcTemplate.queryForObject("select SOCIAL_COUNT from tb_post_social_stat where POST_ID = 1", Integer.class);
	}

	@Test
	void anAnonymousVisitorSeesNoLikesAndLikesNothing() throws Exception {
		this.mockMvc.perform(get(LIKE, "liked"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.count").value(0))
			.andExpect(jsonPath("$.liked").value(false))
			.andExpect(jsonPath("$.applied").doesNotExist());
	}

	@Test
	void appliesALikeOnlyOnceTheQueueIsConsumed() throws Exception {
		String key = ask(post(LIKE, "liked"), me());
		this.mockMvc.perform(get(LIKE, "liked").param("issuedKey", key).with(me()))
			.andExpect(jsonPath("$.applied").value(false))
			.andExpect(jsonPath("$.count").value(0));
		consume();
		this.mockMvc.perform(get(LIKE, "liked").param("issuedKey", key).with(me()))
			.andExpect(jsonPath("$.applied").value(true))
			.andExpect(jsonPath("$.liked").value(true))
			.andExpect(jsonPath("$.count").value(1));
		this.mockMvc.perform(get(LIKE, "liked").param("issuedKey", key).with(other()))
			.andExpect(jsonPath("$.applied").value(false))
			.andExpect(jsonPath("$.liked").value(false))
			.andExpect(jsonPath("$.count").value(1));
	}

	@Test
	void countsEachUserOnceAndCancelsWithoutDeletingTheRow() throws Exception {
		ask(post(LIKE, "liked"), me());
		ask(post(LIKE, "liked"), me());
		ask(post(LIKE, "liked"), other());
		consume();
		assertThat(count()).isEqualTo(2);
		String key = ask(delete(LIKE, "liked"), me());
		ask(delete(LIKE, "liked"), me());
		consume();
		assertThat(count()).isEqualTo(1);
		assertThat(this.jdbcTemplate.queryForObject("select IS_VALID from tb_post_social where USER_ID = 101", Boolean.class)).isFalse();
		this.mockMvc.perform(get(LIKE, "liked").with(me())).andExpect(jsonPath("$.liked").value(false));
		assertThat(key).isNotBlank();
	}

	@Test
	void ignoresARequestAppliedAlreadyOrOlderThanTheLastOne() {
		Instant earlier = Instant.parse("2026-11-29T00:00:00Z");
		SocialRequest like = new SocialRequest(1, 101, "k1", SocialAction.LIKE, earlier);
		SocialRequest unlike = new SocialRequest(1, 101, "k2", SocialAction.UNLIKE, earlier.plusSeconds(1));
		this.socialService.apply(like);
		this.socialService.apply(like);
		assertThat(count()).isEqualTo(1);
		this.socialService.apply(unlike);
		this.socialService.apply(like);
		assertThat(count()).isZero();
		this.socialService.apply(new SocialRequest(99, 101, "k3", SocialAction.LIKE, earlier));
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_post_social", Integer.class)).isOne();
	}

	@Test
	void likesOnlyAPublishedPost() throws Exception {
		for (String slug : new String[] { "my-draft", "about", "no-such-post" }) {
			this.mockMvc.perform(post(LIKE, slug).with(me()).with(csrf())).andExpect(status().isNotFound());
		}
		this.mockMvc.perform(get(LIKE, "my-draft").with(me())).andExpect(status().isOk());
		this.mockMvc.perform(get(LIKE, "my-draft")).andExpect(status().isNotFound());
	}

	@Test
	void needsASignedInUserAndTheCsrfToken() throws Exception {
		this.mockMvc.perform(post(LIKE, "liked").with(csrf())).andExpect(status().isUnauthorized());
		this.mockMvc.perform(delete(LIKE, "liked").with(me())).andExpect(status().isForbidden());
	}

	@Test
	void removesTheLikesWithTheirPost() throws Exception {
		ask(post(LIKE, "liked"), me());
		consume();
		this.mockMvc.perform(delete("/public/api/v1/post/liked").with(me()).with(csrf())).andExpect(status().isNoContent());
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_post_social", Integer.class)).isZero();
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_post_social_stat", Integer.class)).isZero();
	}

}
