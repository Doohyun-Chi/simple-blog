package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import jakarta.persistence.EntityManager;

import com.simpleblog.service.SocialConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OidcLoginRequestPostProcessor;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** How the existing post endpoints treat a template: read and liked like a post, never shared, kept in step with its list row. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = """
		insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME) values
		(9001, 'ADR', 'body', 'template-adr', 'template', 'publish', 101, '2026-11-01 00:00:00', '2026-11-01 00:00:00'),
		(9002, 'Retro', 'body', 'template-retro', 'template', 'draft', 101, '2026-11-02 00:00:00', '2026-11-02 00:00:00');
		insert into tb_post_template (POST_ID, SLUG, STATUS, AUTHOR_ID, TEMPLATE_NAME, PURPOSE, MODIFIED_DATETIME) values
		(9001, 'template-adr', 'publish', 101, 'ADR', 'decisions', '2026-11-01 00:00:00'),
		(9002, 'template-retro', 'draft', 101, 'Retro', null, '2026-11-02 00:00:00');
		""")
class PostTemplateRuleTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private SocialConsumer consumer;

	private static OidcLoginRequestPostProcessor me() {
		return TestUsers.signedInWithId("me@example.com", 101);
	}

	private static OidcLoginRequestPostProcessor other() {
		return TestUsers.signedInWithId("other@example.com", 202);
	}

	@Test
	void readsAPublishedTemplateToAnyoneAndADraftOneOnlyToItsAuthor() throws Exception {
		this.mockMvc.perform(get("/public/api/v1/post/template-adr"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.type").value("template"))
			.andExpect(jsonPath("$.canEdit").value(false));
		this.mockMvc.perform(get("/public/api/v1/post/template-retro").with(other())).andExpect(status().isNotFound());
		this.mockMvc.perform(get("/public/api/v1/post/template-retro").with(me())).andExpect(status().isOk());
	}

	@Test
	void likesAPublishedTemplateButNeverSharesOne() throws Exception {
		this.mockMvc.perform(post("/public/api/v1/post/template-adr/like").with(other()).with(csrf()))
			.andExpect(status().isAccepted());
		while (this.consumer.consumeOnce() > 0) {
			// the queue is shared by the test classes, so leave it empty
		}
		this.mockMvc.perform(post("/public/api/v1/post/template-retro/like").with(me()).with(csrf()))
			.andExpect(status().isNotFound());
		this.mockMvc.perform(get("/public/share/template-adr")).andExpect(status().isNotFound());
	}

	@Test
	void keepsTheListRowInStepWhenTheTemplateIsSaved() throws Exception {
		this.mockMvc.perform(put("/public/api/v1/post/template-retro").with(me()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"version": 0, "title": "Retro", "slug": "template-retrospective", "content": "new", "status": "publish"}"""))
			.andExpect(status().isOk());
		this.entityManager.flush();
		Map<String, Object> row = this.jdbcTemplate.queryForMap("select SLUG, STATUS, TEMPLATE_NAME from tb_post_template where POST_ID = 9002");
		assertThat(row).containsEntry("SLUG", "template-retrospective").containsEntry("STATUS", "publish")
			.containsEntry("TEMPLATE_NAME", "Retro");
	}

	@Test
	void removesTheListRowWithTheTemplate() throws Exception {
		this.mockMvc.perform(delete("/public/api/v1/post/template-adr").with(other()).with(csrf())).andExpect(status().isForbidden());
		this.mockMvc.perform(delete("/public/api/v1/post/template-adr").with(me()).with(csrf())).andExpect(status().isNoContent());
		this.entityManager.flush();
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_post_template", Integer.class)).isOne();
	}

	@Test
	void neverListsATemplateWithThePosts() throws Exception {
		this.mockMvc.perform(get("/public/api/v1/posts").with(me()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.posts.length()").value(0));
	}

}
