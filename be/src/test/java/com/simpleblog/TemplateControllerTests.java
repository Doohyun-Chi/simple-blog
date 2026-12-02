package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** The template endpoints against H2 and a temporary media directory. User 101 is me, 202 someone else. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = """
		insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, HASH_TAGS, CREATED_DATETIME, MODIFIED_DATETIME) values
		(8001, 'My ADR', '# Context ![d](/public/api/v1/media/diagram)', 'my-adr', 'post', 'publish', 101, 'ADR', '2026-11-01 00:00:00',
		  '2026-11-01 00:00:00'),
		(8002, 'Their post', 'theirs', 'their-post', 'post', 'publish', 202, null, '2026-11-01 00:00:00', '2026-11-01 00:00:00'),
		(8003, 'Review', 'R ![p](/public/api/v1/media/photo-by-template-review)', 'template-review', 'template', 'publish', 202,
		  'Book', '2026-11-02 00:00:00', '2026-11-02 00:00:00'),
		(8004, 'Draft', 'secret', 'template-draft', 'template', 'draft', 202, null, '2026-11-03 00:00:00', '2026-11-03 00:00:00'),
		(8005, 'Mine', 'mine', 'template-mine', 'template', 'draft', 101, null, '2026-11-04 00:00:00', '2026-11-04 00:00:00');
		insert into tb_post_template (POST_ID, SLUG, STATUS, AUTHOR_ID, TEMPLATE_NAME, PURPOSE, MODIFIED_DATETIME) values
		(8003, 'template-review', 'publish', 202, 'Review', 'books', '2026-11-02 00:00:00'),
		(8004, 'template-draft', 'draft', 202, 'Draft', null, '2026-11-03 00:00:00'),
		(8005, 'template-mine', 'draft', 101, 'Mine', null, '2026-11-04 00:00:00');
		insert into tb_user_setting (USER_ID, NICK, MAIN_THEME, SUB_THEME, ABOUT_NAME, ABOUT_SLUG, WORKING_NAME, WORKING_SLUG,
		  MODIFIED_DATE) values (202, 'Writer', 'm', 's', 'a', 'about', 'w', 'working', '2026-11-01 00:00:00');
		insert into tb_media (ID, SLUG, PROVIDER, MIME_TYPE, LOCATION, SOURCE_TYPE, DATE, OWNER_ID) values
		(8001, 'diagram', 'content', 'image/png', 'd.png', 'drawio', '2026-11-01 00:00:00', 101),
		(8002, 'photo-by-template-review', 'content', 'image/jpeg', 'p.jpg', null, '2026-11-01 00:00:00', 202);
		""")
class TemplateControllerTests {

	private static final String TEMPLATES = "/public/api/v1/templates";

	@TempDir
	static Path directory;

	@DynamicPropertySource
	static void storage(DynamicPropertyRegistry registry) {
		registry.add("simpleblog.media.directory", () -> directory.toString());
	}

	@BeforeAll
	static void files() throws IOException {
		Files.writeString(directory.resolve("d.png"), "png");
		Files.writeString(directory.resolve("d.drawio"), "<mxfile/>");
		Files.writeString(directory.resolve("p.jpg"), "jpg");
	}

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	private static OidcLoginRequestPostProcessor me() {
		return TestUsers.signedInWithId("me@example.com", 101);
	}

	private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
		return request.with(me()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
	}

	@Test
	void listsMyTemplatesThenThePublishedOnesOfOthers() throws Exception {
		this.mockMvc.perform(get(TEMPLATES).with(me()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.templates.length()").value(2))
			.andExpect(jsonPath("$.templates[0].slug").value("template-mine"))
			.andExpect(jsonPath("$.templates[0].mine").value(true))
			.andExpect(jsonPath("$.templates[0].purpose").isEmpty())
			.andExpect(jsonPath("$.templates[0].author").isEmpty())
			.andExpect(jsonPath("$.templates[1].slug").value("template-review"))
			.andExpect(jsonPath("$.templates[1].mine").value(false))
			.andExpect(jsonPath("$.templates[1].purpose").value("books"))
			.andExpect(jsonPath("$.templates[1].author").value("Writer"))
			.andExpect(jsonPath("$.templates[1].modified").value("2026-11-02T00:00:00"));
		this.mockMvc.perform(get(TEMPLATES)).andExpect(status().isUnauthorized());
	}

	@Test
	void createsATemplateFromMyPostWithCopiesOfItsImages() throws Exception {
		this.mockMvc.perform(json(post(TEMPLATES), """
				{"sourceSlug": "my-adr", "name": "ADR", "slug": "template-adr", "purpose": " decisions "}"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.slug").value("template-adr"))
			.andExpect(jsonPath("$.status").value("draft"))
			.andExpect(jsonPath("$.purpose").value("decisions"));
		this.entityManager.flush();
		Map<String, Object> row = this.jdbcTemplate.queryForMap(
				"select TITLE, TYPE, STATUS, CONTENT, HASH_TAGS from tb_post where SLUG = 'template-adr'");
		assertThat(row).containsEntry("TITLE", "ADR").containsEntry("TYPE", "template").containsEntry("STATUS", "draft")
			.containsEntry("CONTENT", "# Context ![d](/public/api/v1/media/diagram-by-template-adr)").containsEntry("HASH_TAGS", "ADR");
		assertThat(this.jdbcTemplate.queryForObject("select CONTENT from tb_post where SLUG = 'my-adr'", String.class))
			.contains("/media/diagram)");
		assertThat(this.jdbcTemplate.queryForObject("select TEMPLATE_NAME from tb_post_template where SLUG = 'template-adr'", String.class))
			.isEqualTo("ADR");
	}

	@Test
	void createsAnEmptyTemplate() throws Exception {
		this.mockMvc.perform(json(post(TEMPLATES), """
				{"name": "Retro", "slug": "template-retro"}"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.purpose").isEmpty());
		this.mockMvc.perform(get("/public/api/v1/post/template-retro").with(me()))
			.andExpect(jsonPath("$.content").value(""))
			.andExpect(jsonPath("$.type").value("template"));
	}

	@Test
	void refusesAnotherUsersSourceATakenSlugAndABlankName() throws Exception {
		this.mockMvc.perform(json(post(TEMPLATES), """
				{"sourceSlug": "their-post", "name": "T", "slug": "template-t"}"""))
			.andExpect(status().isForbidden());
		this.mockMvc.perform(json(post(TEMPLATES), """
				{"sourceSlug": "nothing", "name": "T", "slug": "template-t"}"""))
			.andExpect(status().isNotFound());
		this.mockMvc.perform(json(post(TEMPLATES), """
				{"name": "T", "slug": "my-adr"}"""))
			.andExpect(status().isConflict());
		this.mockMvc.perform(json(post(TEMPLATES), """
				{"name": " ", "slug": "template-t"}"""))
			.andExpect(status().isBadRequest());
		this.mockMvc.perform(json(post(TEMPLATES), """
				{"name": "T", "slug": "template t"}"""))
			.andExpect(status().isBadRequest());
	}

	@Test
	void renamesMyTemplateOnly() throws Exception {
		this.mockMvc.perform(json(put(TEMPLATES + "/template-mine"), """
				{"name": "Mine renamed", "purpose": "weekly"}"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.name").value("Mine renamed"))
			.andExpect(jsonPath("$.purpose").value("weekly"));
		this.entityManager.flush();
		assertThat(this.jdbcTemplate.queryForObject("select TITLE from tb_post where ID = 8005", String.class)).isEqualTo("Mine renamed");
		this.mockMvc.perform(json(put(TEMPLATES + "/template-review"), """
				{"name": "Taken over"}"""))
			.andExpect(status().isForbidden());
		this.mockMvc.perform(json(put(TEMPLATES + "/my-adr"), """
				{"name": "Not a template"}"""))
			.andExpect(status().isNotFound());
	}

	@Test
	void leavesThePostAndItsVersionAloneWhenTheNameEqualsTheTitle() throws Exception {
		this.mockMvc.perform(json(put(TEMPLATES + "/template-mine"), """
				{"name": "Mine", "purpose": "only the purpose"}"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.purpose").value("only the purpose"));
		this.entityManager.flush();
		assertThat(this.jdbcTemplate.queryForObject("select VERSION from tb_post where ID = 8005", Long.class)).isZero();
		this.mockMvc.perform(json(put(TEMPLATES + "/template-mine"), """
				{"name": "Mine renamed", "purpose": "only the purpose"}""")).andExpect(status().isOk());
		this.entityManager.flush();
		assertThat(this.jdbcTemplate.queryForObject("select VERSION from tb_post where ID = 8005", Long.class)).isEqualTo(1L);
	}

	@Test
	void copiesAPublishedTemplateForANewPostWithoutMakingThePost() throws Exception {
		this.mockMvc.perform(json(post(TEMPLATES + "/template-review/post"), """
				{"title": "Dune", "slug": "Dune-Review"}"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.content").value("R ![p](/public/api/v1/media/photo-in-dune-review)"))
			.andExpect(jsonPath("$.hashTags").value("Book"))
			.andExpect(jsonPath("$.medias[0]").value("photo-in-dune-review"));
		this.entityManager.flush();
		assertThat(this.jdbcTemplate.queryForObject("select OWNER_ID from tb_media where SLUG = 'photo-in-dune-review'", Long.class))
			.isEqualTo(101L);
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_post where SLUG = 'Dune-Review'", Integer.class)).isZero();
	}

	@Test
	void refusesADraftTemplateOfAnotherUserAPostAndATakenSlug() throws Exception {
		this.mockMvc.perform(json(post(TEMPLATES + "/template-draft/post"), """
				{"title": "T", "slug": "new-post"}"""))
			.andExpect(status().isNotFound());
		this.mockMvc.perform(json(post(TEMPLATES + "/my-adr/post"), """
				{"title": "T", "slug": "new-post"}"""))
			.andExpect(status().isNotFound());
		this.mockMvc.perform(json(post(TEMPLATES + "/template-mine/post"), """
				{"title": "T", "slug": "my-adr"}"""))
			.andExpect(status().isConflict());
		this.mockMvc.perform(json(post(TEMPLATES + "/template-mine/post"), """
				{"title": "T", "slug": "new-post"}"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.medias.length()").value(0))
			.andExpect(jsonPath("$.hashTags").value(""));
	}

}
