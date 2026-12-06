package com.simpleblog;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * GET /public/api/v1/highlights: the published posts with likes, most liked first, kept in the cache until a post changes.
 * Posts 1 to 4 are highlights; the draft (5), the page (6), the post nobody liked (7) and the one whose likes are 0 (8) are not.
 */
@SpringBootTest(properties = "simpleblog.highlight.cache-timeout=1h")
@AutoConfigureMockMvc
@Sql(statements = """
		delete from tb_post_social_stat;
		delete from tb_post;
		delete from tb_user;
		insert into tb_user (ID, EMAIL, PROVIDER, REGISTERED_DATE) values (1, 'owner@example.com', 'google', now());
		insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, AUTHOR_NICK, CREATED_DATETIME, PUBLISHED_DATETIME, MODIFIED_DATETIME) values
		(1, 'A', 'a ![i](/m/a.png)', 'a', 'post', 'publish', 1, 'Chi', '2026-11-01 00:00:00', '2026-11-01 00:00:00', '2026-11-01 00:00:00'),
		(2, 'B', 'b', 'b', 'post', 'publish', 1, 'Chi', '2026-11-02 00:00:00', '2026-11-02 00:00:00', '2026-11-02 00:00:00'),
		(3, 'C', 'c', 'c', 'post', 'publish', 1, 'Chi', '2026-11-03 00:00:00', '2026-11-03 00:00:00', '2026-11-03 00:00:00'),
		(4, 'D', 'd', 'd', 'post', 'publish', 1, 'Chi', '2026-11-03 00:00:00', '2026-11-03 00:00:00', '2026-11-03 00:00:00'),
		(5, 'Draft', 'x', 'draft', 'post', 'draft', 1, 'Chi', '2026-11-04 00:00:00', null, '2026-11-04 00:00:00'),
		(6, 'Page', 'x', 'page', 'page', 'publish', 1, 'Chi', '2026-11-04 00:00:00', '2026-11-04 00:00:00', '2026-11-04 00:00:00'),
		(7, 'Unliked', 'x', 'unliked', 'post', 'publish', 1, 'Chi', '2026-11-04 00:00:00', '2026-11-04 00:00:00', '2026-11-04 00:00:00'),
		(8, 'Zero', 'x', 'zero', 'post', 'publish', 1, 'Chi', '2026-11-04 00:00:00', '2026-11-04 00:00:00', '2026-11-04 00:00:00');
		insert into tb_post_social_stat (ID, POST_ID, SOCIAL_COUNT) values
		(1, 1, 3), (2, 2, 5), (3, 3, 3), (4, 4, 3), (5, 5, 9), (6, 6, 9), (7, 8, 0);
		update tb_post set THUMBNAIL_URL = '/m/a.png', POST_SUMMARY = 'a' where ID = 1;
		update tb_post set POST_SUMMARY = 'b' where ID = 2;
		""")
class HighlightControllerTests {

	private static final String HIGHLIGHTS = "/public/api/v1/highlights";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private CacheManager cacheManager;

	@BeforeEach
	void startWithAnEmptyCache() {
		this.cacheManager.getCache("highlights").clear();
	}

	/** These tests commit, so they leave no rows behind for the tests that roll back. */
	@AfterEach
	void removeCommittedRows() {
		this.jdbcTemplate.update("delete from tb_post_social_stat");
		this.jdbcTemplate.update("delete from tb_post");
		this.jdbcTemplate.update("delete from tb_user");
	}

	private ResultActions highlights(String limit) throws Exception {
		return this.mockMvc.perform(limit == null ? get(HIGHLIGHTS) : get(HIGHLIGHTS).param("limit", limit));
	}

	@Test
	void ranksByLikesThenPublishTimeThenId() throws Exception {
		highlights(null).andExpect(status().isOk()).andExpect(jsonPath("$.posts[*].id", contains(2, 4, 3, 1)));
	}

	@Test
	void givesTheCardOfEachPostWithItsLikes() throws Exception {
		highlights("1").andExpect(status().isOk())
			.andExpect(jsonPath("$.posts", hasSize(1)))
			.andExpect(jsonPath("$.posts[0].title").value("B"))
			.andExpect(jsonPath("$.posts[0].slug").value("b"))
			.andExpect(jsonPath("$.posts[0].published").value("2026-11-02T00:00:00"))
			.andExpect(jsonPath("$.posts[0].author").value("Chi"))
			.andExpect(jsonPath("$.posts[0].likes").value(5))
			.andExpect(jsonPath("$.posts[0].thumbnail").value((Object) null))
			.andExpect(jsonPath("$.posts[0].excerpt").value("b"))
			.andExpect(jsonPath("$.posts[0].liked").doesNotExist());
		highlights("30").andExpect(jsonPath("$.posts[3].thumbnail").value("http://localhost/m/a.png"));
	}

	@Test
	void givesNoCardDataForAPostNotProcessedYet() throws Exception {
		highlights("30").andExpect(jsonPath("$.posts[1].id").value(4))
			.andExpect(jsonPath("$.posts[1].thumbnail").value((Object) null))
			.andExpect(jsonPath("$.posts[1].excerpt").value((Object) null));
	}

	@Test
	void givesEachOriginItsOwnThumbnails() throws Exception {
		highlights("30").andExpect(jsonPath("$.posts[3].thumbnail").value("http://localhost/m/a.png"));
		this.mockMvc.perform(get(HIGHLIGHTS).param("limit", "30").with((request) -> {
			request.setServerName("blog.example.com");
			return request;
		})).andExpect(jsonPath("$.posts[3].thumbnail").value("http://blog.example.com/m/a.png"));
		highlights("30").andExpect(jsonPath("$.posts[3].thumbnail").value("http://localhost/m/a.png"));
	}

	@Test
	void limitsTheCountAndAnswersAnEmptyListWithoutLikes() throws Exception {
		highlights("2").andExpect(jsonPath("$.posts[*].id", contains(2, 4)));
		this.jdbcTemplate.update("delete from tb_post_social_stat");
		this.cacheManager.getCache("highlights").clear();
		highlights(null).andExpect(status().isOk()).andExpect(jsonPath("$.posts", hasSize(0)));
	}

	@Test
	void answersWithTheConfiguredLimitWhenTheRequestHasNone() throws Exception {
		highlights("30").andExpect(status().isOk()).andExpect(jsonPath("$.posts", hasSize(4)));
		highlights("").andExpect(status().isOk()).andExpect(jsonPath("$.posts", hasSize(4)));
		for (int id = 9; id < 40; id++) {
			this.jdbcTemplate.update("insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, AUTHOR_NICK, CREATED_DATETIME,"
					+ " PUBLISHED_DATETIME, MODIFIED_DATETIME) values (?, 'T', 't', ?, 'post', 'publish', 1, 'Chi', now(), now(), now())", id, "t" + id);
			this.jdbcTemplate.update("insert into tb_post_social_stat (ID, POST_ID, SOCIAL_COUNT) values (?, ?, 1)", id, id);
		}
		this.cacheManager.getCache("highlights").clear();
		highlights(null).andExpect(jsonPath("$.posts", hasSize(30)));
		highlights("").andExpect(jsonPath("$.posts", hasSize(30)));
	}

	@Test
	void refusesALimitOutsideOneToThirtyOrNotAnInteger() throws Exception {
		for (String limit : new String[] { "0", "31", "-1", "six", "1.5" }) {
			highlights(limit).andExpect(status().isBadRequest());
		}
	}

	@Test
	void keepsTheAnswerUntilAPostChanges() throws Exception {
		highlights(null).andExpect(jsonPath("$.posts", hasSize(4)));
		this.jdbcTemplate.update("insert into tb_post_social_stat (ID, POST_ID, SOCIAL_COUNT) values (8, 7, 7)");
		highlights(null).andExpect(jsonPath("$.posts", hasSize(4)));
		highlights("5").andExpect(jsonPath("$.posts[0].id").value(7));
	}

	@Test
	void dropsAPostMadeADraftOrDeleted() throws Exception {
		highlights(null).andExpect(jsonPath("$.posts[0].id").value(2));
		this.mockMvc.perform(put("/public/api/v1/post/{slug}", "b").with(TestUsers.signedIn()).with(csrf())
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"version\": 0, \"title\": \"B\", \"slug\": \"b\", \"content\": \"b\", \"status\": \"draft\"}"))
			.andExpect(status().isOk());
		highlights(null).andExpect(jsonPath("$.posts[*].id", contains(4, 3, 1)));
		this.mockMvc.perform(delete("/public/api/v1/post/{slug}", "d").with(TestUsers.signedIn()).with(csrf()))
			.andExpect(status().is2xxSuccessful());
		highlights(null).andExpect(jsonPath("$.posts[*].id", contains(3, 1)));
	}

}
