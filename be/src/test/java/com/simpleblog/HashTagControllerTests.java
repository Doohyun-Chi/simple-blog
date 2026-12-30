package com.simpleblog;

import static org.hamcrest.Matchers.contains;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The tag cloud and the rebuild of the tags against H2. The rebuild commits through the transaction of the tag creator, so these
 * tests commit too and remove their rows themselves.
 */
@SpringBootTest
@AutoConfigureMockMvc
class HashTagControllerTests {

	private static final String HASHTAGS = "/public/api/v1/hashtags";

	private static final String INTERNAL = "/internal/api/v1/hashtags";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private long nextPostId = 1000;

	@BeforeEach
	@AfterEach
	void clear() {
		this.jdbcTemplate.update("delete from tb_hashtag_ref");
		this.jdbcTemplate.update("delete from tb_hashtag");
		this.jdbcTemplate.update("delete from tb_post");
	}

	private void insertTag(String word, int count) {
		this.jdbcTemplate.update("insert into tb_hashtag (TAG_WORD, TAG_KEY, REF_COUNT, CREATED_DATETIME) values (?, ?, ?, now())",
				word, word.toLowerCase(), count);
	}

	private void insertPost(long id, String type, String status, String hashTags) {
		this.jdbcTemplate.update("""
				insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, HASH_TAGS, CREATED_DATETIME, MODIFIED_DATETIME)
				values (?, 't', 'c', ?, ?, ?, 1, ?, '2026-11-05 00:45:11', '2026-11-05 00:45:11')""", id, "slug-" + id, type, status, hashTags);
	}

	/** Links the tag to {@code count} published posts, so the public list, which counts published posts, lists it. */
	private void carryInPublishedPosts(String word, int count) {
		for (int i = 0; i < count; i++) {
			long postId = this.nextPostId++;
			insertPost(postId, "post", "publish", word);
			this.jdbcTemplate.update("insert into tb_hashtag_ref (TAG_ID, POST_ID) values ((select ID from tb_hashtag where TAG_KEY = ?), ?)",
					word.toLowerCase(), postId);
		}
	}

	private Map<String, Integer> counts() {
		return this.jdbcTemplate.queryForList("select TAG_WORD, REF_COUNT from tb_hashtag")
			.stream()
			.collect(java.util.stream.Collectors.toMap((row) -> (String) row.get("TAG_WORD"), (row) -> (Integer) row.get("REF_COUNT")));
	}

	@Test
	void listsTheTagsSomePostCarriesTheMostUsedFirstThenByWord() throws Exception {
		insertTag("beta", 3);
		insertTag("Zed", 7);
		insertTag("alpha", 3);
		carryInPublishedPosts("beta", 3);
		carryInPublishedPosts("Zed", 7);
		carryInPublishedPosts("alpha", 3);
		insertTag("empty", 0);
		this.mockMvc.perform(get(HASHTAGS))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.hashtags[*].word", contains("Zed", "alpha", "beta")))
			.andExpect(jsonPath("$.hashtags[*].count", contains(7, 3, 3)));
	}

	@Test
	void listsNothingWithoutTags() throws Exception {
		this.mockMvc.perform(get(HASHTAGS)).andExpect(status().isOk()).andExpect(jsonPath("$.hashtags.length()").value(0));
	}

	@Test
	void cutsTheListAtTheLimitAndAnswersTheFirstHundredByDefault() throws Exception {
		for (int i = 1; i <= 105; i++) {
			insertTag("tag" + String.format("%03d", i), 1);
			carryInPublishedPosts("tag" + String.format("%03d", i), 1);
		}
		this.mockMvc.perform(get(HASHTAGS).param("limit", "2"))
			.andExpect(jsonPath("$.hashtags[*].word", contains("tag001", "tag002")));
		this.mockMvc.perform(get(HASHTAGS)).andExpect(jsonPath("$.hashtags.length()").value(100));
		this.mockMvc.perform(get(HASHTAGS).param("limit", "200")).andExpect(jsonPath("$.hashtags.length()").value(105));
		this.mockMvc.perform(get(HASHTAGS).param("limit", "")).andExpect(jsonPath("$.hashtags.length()").value(100));
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "-1", "201", "abc", "1.5" })
	void rejectsALimitOutsideTheSpec(String limit) throws Exception {
		this.mockMvc.perform(get(HASHTAGS).param("limit", limit)).andExpect(status().isBadRequest());
	}

	@Test
	void rebuildsTheTagsFromTheCurrentHashTagsOfEveryPostOfTypePost() throws Exception {
		insertPost(1, "post", "publish", "Java, spring #boot");
		insertPost(2, "post", "draft", "java kotlin");
		insertPost(3, "post", "private", null);
		insertPost(4, "page", "publish", "page-only");
		insertPost(5, "template", "draft", "template-only");
		this.mockMvc.perform(put(INTERNAL))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.postCount").value(3))
			.andExpect(jsonPath("$.tagCount").value(4));
		assertThat(counts()).containsExactlyInAnyOrderEntriesOf(Map.of("Java", 2, "spring", 1, "boot", 1, "kotlin", 1));
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_hashtag_ref", Integer.class)).isEqualTo(5);
	}

	@Test
	void rebuildsTheSameResultWhenItRunsAgainAndMendsWrongRowsAndCounts() throws Exception {
		insertPost(1, "post", "publish", "java spring");
		this.mockMvc.perform(put(INTERNAL)).andExpect(status().isOk());
		this.jdbcTemplate.update("update tb_hashtag set REF_COUNT = 9 where TAG_KEY = 'java'");
		this.jdbcTemplate.update("delete from tb_hashtag_ref where TAG_ID = (select ID from tb_hashtag where TAG_KEY = 'spring')");
		this.jdbcTemplate.update("insert into tb_hashtag_ref (TAG_ID, POST_ID) values ((select ID from tb_hashtag where TAG_KEY = 'java'), 77)");
		this.mockMvc.perform(put(INTERNAL))
			.andExpect(jsonPath("$.postCount").value(1))
			.andExpect(jsonPath("$.tagCount").value(2));
		assertThat(counts()).containsExactlyInAnyOrderEntriesOf(Map.of("java", 1, "spring", 1));
		List<Long> posts = this.jdbcTemplate.queryForList("select POST_ID from tb_hashtag_ref", Long.class);
		assertThat(posts).containsOnly(1L);
	}

	@Test
	void keepsATagNoPostCarriesAnymoreWithACountOfZero() throws Exception {
		insertTag("old", 4);
		insertPost(1, "post", "publish", "new");
		this.mockMvc.perform(put(INTERNAL)).andExpect(jsonPath("$.tagCount").value(2));
		assertThat(counts()).containsExactlyInAnyOrderEntriesOf(Map.of("old", 0, "new", 1));
		this.mockMvc.perform(get(HASHTAGS)).andExpect(jsonPath("$.hashtags[*].word", contains("new")));
	}

	@Test
	void rebuildsWithoutPosts() throws Exception {
		this.mockMvc.perform(put(INTERNAL))
			.andExpect(jsonPath("$.postCount").value(0))
			.andExpect(jsonPath("$.tagCount").value(0));
	}

}
