package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.Executor;

import com.simpleblog.dto.PostSaved;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The thumbnail and the summary of a saved post are written after the save commits, by the executor of the post processing, and
 * without touching what the editor's next save depends on. These tests commit, so they remove their rows themselves.
 */
@SpringBootTest(properties = "concurrent.max=2")
@AutoConfigureMockMvc
class PostProcessingTests {

	private static final String CONTENT = "Hello **world** ![pic](/public/api/v1/media/pic) end";

	private static final Duration NOT_AT_ALL = Duration.ofMillis(600);

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private ApplicationEventPublisher events;

	@Autowired
	private TransactionTemplate transaction;

	@Autowired
	private ApplicationContext context;

	@BeforeEach
	void addAPostNeverProcessed() {
		this.jdbcTemplate.update("delete from tb_post");
		this.jdbcTemplate.update("delete from tb_user");
		this.jdbcTemplate.update("insert into tb_user (ID, EMAIL, PROVIDER, REGISTERED_DATE) values (1, 'owner@example.com', 'google', now())");
		this.jdbcTemplate.update("""
				insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME, VERSION,
				 MODIFIED_SOURCE) values (1, 'KPI', ?, 'kpi', 'post', 'publish', 1, '2026-11-05 00:45:11', '2026-11-05 00:45:11', 3, 'mcp')""",
				CONTENT);
	}

	@AfterEach
	void removeCommittedRows() {
		this.jdbcTemplate.update("delete from tb_post");
		this.jdbcTemplate.update("delete from tb_user");
	}

	private Map<String, Object> row() {
		return this.jdbcTemplate.queryForMap("select THUMBNAIL_URL, POST_SUMMARY, VERSION, MODIFIED_SOURCE, MODIFIED_DATETIME from tb_post where ID = 1");
	}

	private void awaitProcessed() {
		await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(row().get("POST_SUMMARY")).isEqualTo("Hello world end"));
	}

	@Test
	void keepsTheThumbnailAndTheSummaryAndLeavesTheVersionTheSourceAndTheTimeAlone() {
		Object modified = row().get("MODIFIED_DATETIME");
		this.events.publishEvent(new PostSaved(1L));
		awaitProcessed();
		assertThat(row()).containsEntry("THUMBNAIL_URL", "/public/api/v1/media/pic")
			.containsEntry("VERSION", 3L)
			.containsEntry("MODIFIED_SOURCE", "mcp")
			.containsEntry("MODIFIED_DATETIME", modified);
	}

	@Test
	void queuesNothingBeforeTheSaveCommits() {
		this.transaction.executeWithoutResult((tx) -> {
			this.events.publishEvent(new PostSaved(1L));
			await().during(NOT_AT_ALL).atMost(Duration.ofSeconds(2)).untilAsserted(() -> assertThat(row().get("POST_SUMMARY")).isNull());
		});
		awaitProcessed();
	}

	@Test
	void queuesNothingWhenTheSaveRollsBack() {
		this.transaction.executeWithoutResult((tx) -> {
			this.events.publishEvent(new PostSaved(1L));
			tx.setRollbackOnly();
		});
		await().during(NOT_AT_ALL).atMost(Duration.ofSeconds(2)).untilAsserted(() -> assertThat(row().get("POST_SUMMARY")).isNull());
	}

	@Test
	void processesASavedPostWithoutMakingTheEditorsNextSaveAConflict() throws Exception {
		String created = """
				{"title": "New", "slug": "new", "content": %s}""".formatted(quoted(CONTENT));
		this.mockMvc.perform(post("/public/api/v1/post").with(TestUsers.signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(created)).andExpect(status().isCreated());
		await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(this.jdbcTemplate
			.queryForObject("select POST_SUMMARY from tb_post where SLUG = 'new'", String.class)).isEqualTo("Hello world end"));
		assertThat(this.jdbcTemplate.queryForObject("select VERSION from tb_post where SLUG = 'new'", Long.class)).isZero();
		String edited = """
				{"title": "New", "slug": "new", "content": "Edited", "version": 0}""";
		this.mockMvc.perform(put("/public/api/v1/post/new").with(TestUsers.signedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(edited)).andExpect(status().isOk());
		await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(this.jdbcTemplate
			.queryForMap("select POST_SUMMARY, THUMBNAIL_URL from tb_post where SLUG = 'new'")).containsEntry("POST_SUMMARY", "Edited")
			.containsEntry("THUMBNAIL_URL", null));
	}

	@Test
	void runsOnAnExecutorOfItsOwnThatHoldsAtMostConcurrentMaxThreads() {
		ThreadPoolTaskExecutor executor = this.context.getBean("postProcessingExecutor", ThreadPoolTaskExecutor.class);
		assertThat(executor.getCorePoolSize()).isEqualTo(2);
		assertThat(executor.getMaxPoolSize()).isEqualTo(2);
		Map<String, Executor> executors = this.context.getBeansOfType(Executor.class);
		assertThat(executors).containsKeys("postProcessingExecutor", "applicationTaskExecutor");
		assertThat(executors.get("applicationTaskExecutor")).isNotSameAs(executor);
	}

	private static String quoted(String text) {
		return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
	}

}
