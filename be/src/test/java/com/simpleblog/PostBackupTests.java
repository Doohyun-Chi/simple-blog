package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

import com.simpleblog.config.AsyncConfig;
import com.simpleblog.dto.PostDeleted;
import com.simpleblog.dto.PostSaved;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.service.PostBackfill;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.FileSystemUtils;

/**
 * Every save leaves a backup of its version in the history, after the save commits and off the request: a post, a page and a
 * template are backed up alike, the migration backs up the rows it finds once, and deleting a post removes its history once the
 * deletion commits. These tests commit, so they remove their rows themselves.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PostBackupTests {

	private static final Duration SOON = Duration.ofSeconds(5);

	@TempDir
	static Path directory;

	@DynamicPropertySource
	static void storage(DynamicPropertyRegistry registry) {
		registry.add("simpleblog.history.directory", () -> directory.toString());
	}

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PostRepository postRepository;

	@Autowired
	private ApplicationEventPublisher events;

	@Autowired
	private TransactionTemplate transaction;

	@Autowired
	private ApplicationContext context;

	@BeforeEach
	void addTheOwner() {
		this.jdbcTemplate.update("delete from tb_post");
		this.jdbcTemplate.update("delete from tb_user");
		this.jdbcTemplate.update("insert into tb_user (ID, EMAIL, PROVIDER, REGISTERED_DATE) values (1, 'owner@example.com', 'google', now())");
	}

	@AfterEach
	void removeCommittedRows() throws IOException {
		this.jdbcTemplate.update("delete from tb_post_template");
		this.jdbcTemplate.update("delete from tb_post");
		this.jdbcTemplate.update("delete from tb_user");
		try (Stream<Path> folders = Files.list(directory)) {
			folders.forEach((folder) -> FileSystemUtils.deleteRecursively(folder.toFile()));
		}
	}

	private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
		return request.with(TestUsers.signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
	}

	private long idOf(String slug) {
		return this.jdbcTemplate.queryForObject("select ID from tb_post where SLUG = ?", Long.class, slug);
	}

	private List<String> backupsOf(long postId) {
		Path folder = directory.resolve(Long.toString(postId));
		if (!Files.isDirectory(folder)) {
			return List.of();
		}
		try (Stream<Path> files = Files.list(folder)) {
			return files.map((file) -> file.getFileName().toString()).sorted().toList();
		}
		catch (IOException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private void awaitBackups(long postId, String... names) {
		await().atMost(SOON).untilAsserted(() -> assertThat(backupsOf(postId)).containsExactly(names));
	}

	/** Waits until the executor of the post processing has nothing left to do, the events of the migration included. */
	private void awaitIdle() {
		ThreadPoolTaskExecutor executor = this.context.getBean(AsyncConfig.POST_PROCESSING_EXECUTOR, ThreadPoolTaskExecutor.class);
		await().atMost(SOON).untilAsserted(() -> assertThat(executor.getThreadPoolExecutor().getQueue()).isEmpty());
		await().atMost(SOON).untilAsserted(() -> assertThat(executor.getActiveCount()).isZero());
	}

	@Test
	void backsUpEachSavedVersionWithItsStatusAndTheContentAsItIsInUtf8() throws Exception {
		this.mockMvc.perform(json(post("/public/api/v1/post"), "{\"title\": \"New\", \"slug\": \"new\", \"content\": \"first\"}"))
			.andExpect(status().isCreated());
		long id = idOf("new");
		awaitBackups(id, "0-draft.json");
		String edited = "{\"title\": \"Newer\", \"slug\": \"new\", \"status\": \"publish\", \"version\": 0, \"hashTags\": \"a,b\", \"content\": "
				+ "\"<p>한글 \\\"따옴표\\\" & 😀</p>\"}";
		this.mockMvc.perform(json(put("/public/api/v1/post/new"), edited)).andExpect(status().isOk());
		awaitBackups(id, "0-draft.json", "1-publish.json");
		String json = Files.readString(directory.resolve(id + "/1-publish.json"));
		assertThat(json).contains("\"title\":\"Newer\"")
			.contains("\"hashTags\":\"a,b\"")
			.contains("\"content\":\"<p>한글 \\\"따옴표\\\" & 😀</p>\"");
		assertThat(json).contains("\"modifiedSource\":\"editor\"").contains("\"version\":1");
	}

	@Test
	void backsUpATemplateWhenItIsCreatedAndWhenItIsSaved() throws Exception {
		this.mockMvc.perform(json(post("/public/api/v1/templates"), "{\"name\": \"Retro\", \"slug\": \"template-retro\"}"))
			.andExpect(status().isCreated());
		long id = idOf("template-retro");
		awaitBackups(id, "0-draft.json");
		this.mockMvc.perform(json(put("/public/api/v1/post/template-retro"),
				"{\"title\": \"Retro\", \"slug\": \"template-retro\", \"content\": \"body\", \"version\": 0}")).andExpect(status().isOk());
		awaitBackups(id, "0-draft.json", "1-draft.json");
	}

	@Test
	void backsUpEveryPostPageAndTemplateOfTheMigrationOnlyOnce() throws Exception {
		this.jdbcTemplate.update("""
				insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME, VERSION,
				 MODIFIED_SOURCE) values
				(2001, 'Post', 'a', 'a', 'post', 'publish', 1, '2026-11-05 00:45:11', '2026-11-05 00:45:11', 4, 'mcp'),
				(2002, 'Page', 'b', 'b', 'page', 'publish', 1, '2026-11-05 00:45:11', '2026-11-05 00:45:11', 0, null),
				(2003, 'Template', 'c', 'c', 'template', 'draft', 1, '2026-11-05 00:45:11', '2026-11-05 00:45:11', 2, 'editor')""");
		new PostBackfill(this.postRepository, this.events, true).queueAllWhenEnforced();
		awaitBackups(2001, "4-publish.json");
		awaitBackups(2002, "0-publish.json");
		awaitBackups(2003, "2-draft.json");
		awaitIdle();
		Path file = directory.resolve("2001/4-publish.json");
		Object written = Files.getLastModifiedTime(file);
		new PostBackfill(this.postRepository, this.events, true).queueAllWhenEnforced();
		awaitIdle();
		assertThat(backupsOf(2001)).containsExactly("4-publish.json");
		assertThat(backupsOf(2003)).containsExactly("2-draft.json");
		assertThat(Files.getLastModifiedTime(file)).isEqualTo(written);
	}

	@Test
	void removesTheHistoryWhenThePostIsDeletedAndKeepsItWhenTheDeletionRollsBack() throws Exception {
		this.mockMvc.perform(json(post("/public/api/v1/post"), "{\"title\": \"New\", \"slug\": \"gone\", \"content\": \"x\"}"))
			.andExpect(status().isCreated());
		long id = idOf("gone");
		awaitBackups(id, "0-draft.json");
		this.transaction.executeWithoutResult((tx) -> {
			this.events.publishEvent(new PostDeleted(id));
			tx.setRollbackOnly();
		});
		assertThat(backupsOf(id)).containsExactly("0-draft.json");
		this.mockMvc.perform(delete("/public/api/v1/post/gone").with(TestUsers.signedIn()).with(csrf())).andExpect(status().isNoContent());
		assertThat(backupsOf(id)).isEmpty();
		assertThat(directory.resolve(Long.toString(id))).doesNotExist();
	}

	@Test
	void backsUpNothingForAPostDeletedBeforeItsBackupRan() {
		this.events.publishEvent(new PostSaved(4040L));
		awaitIdle();
		assertThat(backupsOf(4040)).isEmpty();
	}

}
