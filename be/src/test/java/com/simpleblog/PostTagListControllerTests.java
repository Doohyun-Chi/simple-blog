package com.simpleblog;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * GET /public/api/v1/posts?queryType=tag against H2. The tag java is carried by posts 11 (published long ago), 12 (published), 13 (a
 * draft of user 201), 14 (a draft of user 202) and 15 (a page); the tag spring only by 12 and the tag unused by none.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = """
		insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME, THUMBNAIL_URL) values
		(11, 'Old', 'c', 'old', 'post', 'publish', 201, '2019-12-31 15:00:00', '2019-12-31 15:00:00', null),
		(12, 'New', 'c', 'new', 'post', 'publish', 202, '2026-11-05 00:45:11', '2026-11-05 00:45:11', '/public/api/v1/media/pic'),
		(13, 'Mine', 'c', 'mine', 'post', 'draft', 201, '2026-11-06 00:00:00', '2026-11-06 00:00:00', null),
		(14, 'Theirs', 'c', 'theirs', 'post', 'draft', 202, '2026-11-07 00:00:00', '2026-11-07 00:00:00', null),
		(15, 'Page', 'c', 'page', 'page', 'publish', 201, '2026-11-08 00:00:00', '2026-11-08 00:00:00', null);
		insert into tb_hashtag (ID, TAG_WORD, TAG_KEY, REF_COUNT, CREATED_DATETIME) values
		(1, 'Java', 'java', 5, '2026-11-01 00:00:00'), (2, 'spring', 'spring', 1, '2026-11-01 00:00:00'),
		(3, 'unused', 'unused', 0, '2026-11-01 00:00:00');
		insert into tb_hashtag_ref (TAG_ID, POST_ID) values (1, 11), (1, 12), (1, 13), (1, 14), (1, 15), (2, 12);
		""")
class PostTagListControllerTests {

	private static final String POSTS = "/public/api/v1/posts";

	@Autowired
	private MockMvc mockMvc;

	@ParameterizedTest
	@ValueSource(strings = { "java", "Java", "JAVA" })
	void listsThePublishedPostsOfTheTagWhateverTheCaseOfTheQuery(String query) throws Exception {
		this.mockMvc.perform(get(POSTS).param("queryType", "tag").param("query", query))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts[*].id", contains(12, 11)))
			.andExpect(jsonPath("$.hasNext").value(false));
	}

	@Test
	void addsTheDraftsOfTheSignedInUserAndNoOneElsesAndNoPage() throws Exception {
		this.mockMvc.perform(get(POSTS).param("queryType", "tag").param("query", "java").with(TestUsers.signedInWithId("a@example.com", 201)))
			.andExpect(jsonPath("$.posts[*].id", contains(13, 12, 11)));
	}

	@Test
	void listsOnlyThePostsOfTheSignedInUserWithTheScopeMine() throws Exception {
		this.mockMvc.perform(get(POSTS).param("queryType", "tag").param("query", "java").param("scope", "mine")
			.with(TestUsers.signedInWithId("a@example.com", 201)))
			.andExpect(jsonPath("$.posts[*].id", contains(13, 11)));
		this.mockMvc.perform(get(POSTS).param("queryType", "tag").param("query", "java").param("scope", "mine"))
			.andExpect(jsonPath("$.posts.length()").value(0));
	}

	@Test
	void pagesTheListLikeTheKeywordSearch() throws Exception {
		this.mockMvc.perform(get(POSTS).param("queryType", "tag").param("query", "java").param("limit", "1"))
			.andExpect(jsonPath("$.posts[*].id", contains(12)))
			.andExpect(jsonPath("$.hasNext").value(true));
		this.mockMvc.perform(get(POSTS).param("queryType", "tag").param("query", "java").param("limit", "1").param("offset", "1"))
			.andExpect(jsonPath("$.posts[*].id", contains(11)))
			.andExpect(jsonPath("$.hasNext").value(false));
	}

	@Test
	void addsTheCardDataInTheCardView() throws Exception {
		this.mockMvc.perform(get(POSTS).param("queryType", "tag").param("query", "java").param("view", "card"))
			.andExpect(jsonPath("$.posts[0].thumbnail").value("http://localhost/public/api/v1/media/pic"))
			.andExpect(jsonPath("$.posts[1].thumbnail").doesNotExist());
	}

	@Test
	void tellsWhetherTheViewerLikesThePostsOfTheTag() throws Exception {
		this.mockMvc.perform(get(POSTS).param("queryType", "tag").param("query", "spring"))
			.andExpect(jsonPath("$.posts[0].id").value(12))
			.andExpect(jsonPath("$.posts[0].likes").value(0))
			.andExpect(jsonPath("$.posts[0].liked").value(false));
	}

	@ParameterizedTest
	@ValueSource(strings = { "unused", "nothing", "#java", "java spring", "java,spring", "jav" })
	void answersAnEmptyListForATagWithoutPostsAndForTextThatIsNoTag(String query) throws Exception {
		this.mockMvc.perform(get(POSTS).param("queryType", "tag").param("query", query))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts.length()").value(0))
			.andExpect(jsonPath("$.hasNext").value(false));
	}

	@Test
	void listsEveryPublishedPostWithoutAQueryAsTheKeywordSearchDoes() throws Exception {
		this.mockMvc.perform(get(POSTS).param("queryType", "tag"))
			.andExpect(jsonPath("$.posts[*].id", contains(12, 11)));
	}

	@ParameterizedTest
	@ValueSource(strings = { "", " " })
	void rejectsABlankQuery(String query) throws Exception {
		this.mockMvc.perform(get(POSTS).param("queryType", "tag").param("query", query)).andExpect(status().isBadRequest());
	}

}
