package com.simpleblog;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * The integrations of templates (be/apispec.yaml, TemplateSummary.integrations): a template made from a post copies its integrations, the
 * list answers them, and a post started from a template answers them too. User 101 is me, 202 a writer whose template is published.
 * Each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = """
		insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME) values
		(8101, 'Source', 'body', 'source', 'post', 'publish', 101, '2026-11-01 00:00:00', '2026-11-01 00:00:00'),
		(8103, 'Review', 'R', 'template-review', 'template', 'publish', 202, '2026-11-02 00:00:00', '2026-11-02 00:00:00');
		insert into tb_post_template (POST_ID, SLUG, STATUS, AUTHOR_ID, TEMPLATE_NAME, PURPOSE, MODIFIED_DATETIME) values
		(8103, 'template-review', 'publish', 202, 'Review', null, '2026-11-02 00:00:00');
		insert into tb_post_integration (POST_ID, INTEGRATION_TYPE, CREATED_DATETIME) values
		(8101, 'ARCHITECTURE', '2026-11-01 00:00:00'),
		(8103, 'ARCHITECTURE', '2026-11-02 00:00:00');
		""")
class TemplateIntegrationTests {

	private static final String TEMPLATES = "/public/api/v1/templates";

	@Autowired
	private MockMvc mockMvc;

	@Test
	void aTemplateMadeFromAPostCopiesItsIntegrations() throws Exception {
		this.mockMvc.perform(post(TEMPLATES).with(TestUsers.signedInWithId("owner@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"sourceSlug\": \"source\", \"name\": \"ADR\", \"slug\": \"template-adr\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.integrations[0]").value("ARCHITECTURE"));
		this.mockMvc.perform(get(TEMPLATES).with(TestUsers.signedInWithId("owner@example.com", 101)))
			.andExpect(jsonPath("$.templates[0].slug").value("template-adr"))
			.andExpect(jsonPath("$.templates[0].integrations[0]").value("ARCHITECTURE"));
	}

	@Test
	void aTemplateWithoutASourceAnswersAnEmptyList() throws Exception {
		this.mockMvc.perform(post(TEMPLATES).with(TestUsers.signedInWithId("owner@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Empty\", \"slug\": \"template-empty\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.integrations.length()").value(0));
	}

	@Test
	void theListAnswersTheIntegrationsOfOthersPublishedTemplates() throws Exception {
		this.mockMvc.perform(get(TEMPLATES).with(TestUsers.signedInWithId("owner@example.com", 101)))
			.andExpect(jsonPath("$.templates[0].slug").value("template-review"))
			.andExpect(jsonPath("$.templates[0].integrations[0]").value("ARCHITECTURE"));
	}

	@Test
	void aPostStartedFromATemplateAnswersItsIntegrations() throws Exception {
		this.mockMvc.perform(post(TEMPLATES + "/template-review/post").with(TestUsers.signedInWithId("owner@example.com", 101)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"title\": \"New\", \"slug\": \"new-from-review\"}"))
			.andExpect(jsonPath("$.integrations[0]").value("ARCHITECTURE"));
	}

}
