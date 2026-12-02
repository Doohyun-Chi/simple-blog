package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.simpleblog.entity.Post;
import com.simpleblog.exception.PostConflictAdvice;

/**
 * The overwrite protection of be/apispec.yaml: the version of PUT /public/api/v1/post/{slug}, its 409 with the latest post, and
 * GET /public/api/v1/post/{slug}/version.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = """
		insert into tb_user (ID, EMAIL, PROVIDER, REGISTERED_DATE) values (1, 'owner@example.com', 'google', now());
		insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME, VERSION, MODIFIED_SOURCE)
		values (1001, 'KPI', 'agent text', 'kpi', 'post', 'draft', 1, '2020-01-01 00:00:00', '2020-01-02 00:00:00', 8, 'mcp'),
		(1002, 'Old', 'old', 'old-row', 'post', 'draft', 1, '2020-01-01 00:00:00', '2020-01-02 00:00:00', 0, null),
		(1003, 'Taken', 'x', 'taken', 'post', 'draft', 1, '2020-01-01 00:00:00', '2020-01-02 00:00:00', 0, null);
		""")
class PostVersionControllerTests {

	private static final String POST = "/public/api/v1/post";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private PostConflictAdvice advice;

	private MockHttpServletRequestBuilder update(String slug, String body) {
		return put(POST + "/{slug}", slug).with(TestUsers.signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
	}

	private static String body(String versionField, String title, String slug) {
		return "{" + versionField + "\"title\": \"" + title + "\", \"slug\": \"" + slug + "\", \"content\": \"mine\"}";
	}

	private Map<String, Object> row(String slug) {
		this.entityManager.flush();
		return this.jdbcTemplate.queryForMap("select * from tb_post where slug = ?", slug);
	}

	@Test
	void readsTheVersionAndWhereTheLastSaveCameFrom() throws Exception {
		this.mockMvc.perform(get(POST + "/kpi").with(TestUsers.signedIn()))
			.andExpect(jsonPath("$.version").value(8))
			.andExpect(jsonPath("$.modifiedSource").value("mcp"));
		this.mockMvc.perform(get(POST + "/old-row").with(TestUsers.signedIn()))
			.andExpect(jsonPath("$.version").value(0))
			.andExpect(jsonPath("$.modifiedSource").value(org.hamcrest.Matchers.nullValue()));
		this.mockMvc.perform(get(POST + "/kpi/version").with(TestUsers.signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.version").value(8))
			.andExpect(jsonPath("$.modifiedSource").value("mcp"))
			.andExpect(jsonPath("$.modified").value("2020-01-02T00:00:00"));
	}

	@Test
	void hidesTheVersionOfADraftFromOthers() throws Exception {
		this.mockMvc.perform(get(POST + "/kpi/version")).andExpect(status().isNotFound());
		this.mockMvc.perform(get(POST + "/nothing/version").with(TestUsers.signedIn())).andExpect(status().isNotFound());
	}

	@Test
	void savesWithTheCurrentVersionAndAddsOneAndRecordsTheEditor() throws Exception {
		this.mockMvc.perform(update("kpi", body("\"version\": 8, ", "KPI 2", "kpi")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.version").value(9))
			.andExpect(jsonPath("$.modifiedSource").value("editor"));
		assertThat(row("kpi")).containsEntry("VERSION", 9L).containsEntry("MODIFIED_SOURCE", "editor");
		this.mockMvc.perform(update("kpi", body("\"version\": 9, ", "KPI 3", "kpi")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.version").value(10));
	}

	@Test
	void refusesAnOutOfDateVersionWithTheLatestPostAndChangesNothing() throws Exception {
		this.mockMvc.perform(update("kpi", body("\"version\": 7, ", "Changed", "renamed")))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.version").value(8))
			.andExpect(jsonPath("$.title").value("KPI"))
			.andExpect(jsonPath("$.content").value("agent text"))
			.andExpect(jsonPath("$.hashTags").value(""))
			.andExpect(jsonPath("$.modified").value("2020-01-02T00:00:00"))
			.andExpect(jsonPath("$.modifiedSource").value("mcp"));
		assertThat(row("kpi")).containsEntry("VERSION", 8L).containsEntry("TITLE", "KPI").containsEntry("CONTENT", "agent text");
	}

	@Test
	void overwritesWhenTheLatestVersionIsSentBack() throws Exception {
		this.mockMvc.perform(update("kpi", body("\"version\": 3, ", "Mine", "kpi"))).andExpect(status().isConflict());
		this.mockMvc.perform(update("kpi", body("\"version\": 8, ", "Mine", "kpi")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.content").value("mine"));
	}

	@Test
	void rejectsABodyWithoutAVersionOrWithANegativeOne() throws Exception {
		this.mockMvc.perform(update("kpi", body("", "T", "kpi"))).andExpect(status().isBadRequest());
		this.mockMvc.perform(update("kpi", body("\"version\": null, ", "T", "kpi"))).andExpect(status().isBadRequest());
		this.mockMvc.perform(update("kpi", body("\"version\": -1, ", "T", "kpi"))).andExpect(status().isBadRequest());
		assertThat(row("kpi")).containsEntry("VERSION", 8L);
	}

	@Test
	void keepsTheSlugConflictApartFromAVersionConflict() throws Exception {
		this.mockMvc.perform(update("kpi", body("\"version\": 8, ", "T", "taken")))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.version").doesNotExist());
	}

	@Test
	void startsANewPostAtVersionZeroWhateverTheBodySays() throws Exception {
		this.mockMvc.perform(post(POST).with(TestUsers.signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(body("\"version\": 5, ", "Fresh", "fresh")))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.version").value(0))
			.andExpect(jsonPath("$.modifiedSource").value("editor"));
	}

	@Test
	void answersTheLatestPostToASaveThatLostARaceInTheDatabase() {
		var latest = this.advice.conflictOf(new ObjectOptimisticLockingFailureException(Post.class, 1001L));
		assertThat(latest.version()).isEqualTo(8);
		assertThat(latest.content()).isEqualTo("agent text");
	}

}
