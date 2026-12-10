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
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.simpleblog.component.HashTagCreator;
import com.simpleblog.config.AsyncConfig;
import com.simpleblog.dto.PostDeleted;
import com.simpleblog.dto.PostSaved;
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
import org.springframework.util.FileSystemUtils;

/**
 * Every save of a post keeps the rows of its tags in step with its hash tags (HashTagProcessor), after the save commits and off the
 * request. The tags of a save are compared with those of the version before it in the history, so the tests wait for that backup
 * before the next save. These tests commit, so they remove their rows themselves.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PostHashTagTests {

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
	private ApplicationEventPublisher events;

	@Autowired
	private ApplicationContext context;

	@Autowired
	private HashTagCreator creator;

	@BeforeEach
	void addTheOwner() {
		clear();
		this.jdbcTemplate.update("insert into tb_user (ID, EMAIL, PROVIDER, REGISTERED_DATE) values (1, 'owner@example.com', 'google', now())");
	}

	@AfterEach
	void clear() {
		awaitIdle();
		this.jdbcTemplate.update("delete from tb_hashtag_ref");
		this.jdbcTemplate.update("delete from tb_hashtag");
		this.jdbcTemplate.update("delete from tb_post");
		this.jdbcTemplate.update("delete from tb_user");
		try (Stream<Path> folders = Files.list(directory)) {
			folders.forEach((folder) -> FileSystemUtils.deleteRecursively(folder.toFile()));
		}
		catch (IOException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
		return request.with(TestUsers.signedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
	}

	private long create(String slug, String hashTags) throws Exception {
		this.mockMvc.perform(json(post("/public/api/v1/post"),
				"{\"title\": \"T\", \"slug\": \"" + slug + "\", \"content\": \"c\", \"hashTags\": \"" + hashTags + "\"}"))
			.andExpect(status().isCreated());
		return this.jdbcTemplate.queryForObject("select ID from tb_post where SLUG = ?", Long.class, slug);
	}

	private void edit(String slug, long version, String hashTags) throws Exception {
		awaitBackup(slug, version);
		this.mockMvc.perform(json(put("/public/api/v1/post/" + slug),
				"{\"title\": \"T\", \"slug\": \"" + slug + "\", \"content\": \"c\", \"version\": " + version
						+ ", \"hashTags\": \"" + hashTags + "\"}"))
			.andExpect(status().isOk());
	}

	private void awaitBackup(String slug, long version) {
		long id = this.jdbcTemplate.queryForObject("select ID from tb_post where SLUG = ?", Long.class, slug);
		await().atMost(SOON).until(() -> Files.exists(directory.resolve(id + "/" + version + "-draft.json")));
	}

	private void awaitIdle() {
		ThreadPoolTaskExecutor executor = this.context.getBean(AsyncConfig.POST_PROCESSING_EXECUTOR, ThreadPoolTaskExecutor.class);
		await().atMost(SOON).untilAsserted(() -> assertThat(executor.getThreadPoolExecutor().getQueue()).isEmpty());
		await().atMost(SOON).untilAsserted(() -> assertThat(executor.getActiveCount()).isZero());
	}

	private Map<String, Integer> counts() {
		return this.jdbcTemplate.queryForList("select TAG_WORD, REF_COUNT from tb_hashtag")
			.stream()
			.collect(Collectors.toMap((row) -> (String) row.get("TAG_WORD"), (row) -> (Integer) row.get("REF_COUNT")));
	}

	private void awaitCounts(Map<String, Integer> expected) {
		await().atMost(SOON).untilAsserted(() -> assertThat(counts()).containsExactlyInAnyOrderEntriesOf(expected));
	}

	private List<String> tagsOf(long postId) {
		return this.jdbcTemplate.queryForList(
				"select t.TAG_WORD from tb_hashtag_ref r join tb_hashtag t on t.ID = r.TAG_ID where r.POST_ID = ? order by t.TAG_WORD", String.class,
				postId);
	}

	@Test
	void recordsTheTagsOfASavedPostWhateverItsStatus() throws Exception {
		long id = create("first", "Java, spring #boot");
		awaitCounts(Map.of("Java", 1, "spring", 1, "boot", 1));
		assertThat(tagsOf(id)).containsExactly("Java", "boot", "spring");
	}

	@Test
	void countsTheSameWordInAnyCaseAsOneTagAndShowsTheFirstSpelling() throws Exception {
		create("one", "Java");
		awaitCounts(Map.of("Java", 1));
		create("two", "java JAVA");
		awaitCounts(Map.of("Java", 2));
	}

	@Test
	void addsTheNewTagsAndRemovesTheDroppedOnesOfAnEdit() throws Exception {
		long id = create("edited", "a,b");
		awaitCounts(Map.of("a", 1, "b", 1));
		edit("edited", 0, "b c");
		awaitCounts(Map.of("a", 0, "b", 1, "c", 1));
		assertThat(tagsOf(id)).containsExactly("b", "c");
		edit("edited", 1, "");
		awaitCounts(Map.of("a", 0, "b", 0, "c", 0));
		assertThat(tagsOf(id)).isEmpty();
	}

	@Test
	void comparesWithTheHighestVersionBelowTheCurrentOneWhenTheBackupOfThePreviousVersionIsMissing() throws Exception {
		long id = create("gapped", "a,b");
		awaitCounts(Map.of("a", 1, "b", 1));
		edit("gapped", 0, "b,c");
		awaitCounts(Map.of("a", 0, "b", 1, "c", 1));
		awaitBackup("gapped", 1);
		this.jdbcTemplate.update("update tb_post set HASH_TAGS = 'c,d', VERSION = 3 where ID = ?", id);
		this.events.publishEvent(new PostSaved(id));
		awaitCounts(Map.of("a", 0, "b", 0, "c", 1, "d", 1));
	}

	@Test
	void leavesTheCountAloneWhenTheRowOfADroppedTagIsGone() throws Exception {
		create("lost", "a b");
		awaitCounts(Map.of("a", 1, "b", 1));
		this.jdbcTemplate.update("delete from tb_hashtag_ref where TAG_ID = (select ID from tb_hashtag where TAG_KEY = 'b')");
		edit("lost", 0, "a");
		awaitIdle();
		assertThat(counts()).containsExactlyInAnyOrderEntriesOf(Map.of("a", 1, "b", 1));
	}

	@Test
	void countsNothingTwiceWhenTheEventComesAgain() throws Exception {
		long id = create("again", "a b");
		awaitCounts(Map.of("a", 1, "b", 1));
		this.events.publishEvent(new PostSaved(id));
		this.events.publishEvent(new PostSaved(id));
		awaitIdle();
		assertThat(counts()).containsExactlyInAnyOrderEntriesOf(Map.of("a", 1, "b", 1));
	}

	@Test
	void takesTheDeletedPostOffItsTagsByTheRowsBecauseItsHistoryIsGone() throws Exception {
		long id = create("gone", "a b");
		create("stays", "a");
		awaitCounts(Map.of("a", 2, "b", 1));
		this.mockMvc.perform(delete("/public/api/v1/post/gone").with(TestUsers.signedIn()).with(csrf())).andExpect(status().isNoContent());
		awaitCounts(Map.of("a", 1, "b", 0));
		assertThat(tagsOf(id)).isEmpty();
	}

	@Test
	void neverLowersACountBelowZero() throws Exception {
		long id = create("drift", "a");
		awaitCounts(Map.of("a", 1));
		this.jdbcTemplate.update("update tb_hashtag set REF_COUNT = 0");
		this.events.publishEvent(new PostDeleted(id));
		awaitIdle();
		assertThat(counts()).containsExactlyInAnyOrderEntriesOf(Map.of("a", 0));
		assertThat(tagsOf(id)).isEmpty();
	}

	@Test
	void recordsNothingForAPageAndATemplate() {
		this.jdbcTemplate.update("""
				insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, HASH_TAGS, CREATED_DATETIME, MODIFIED_DATETIME) values
				(901, 'Page', 'c', 'page', 'page', 'publish', 1, 'x', '2026-11-05 00:45:11', '2026-11-05 00:45:11'),
				(902, 'Template', 'c', 'template', 'template', 'draft', 1, 'y', '2026-11-05 00:45:11', '2026-11-05 00:45:11')""");
		this.events.publishEvent(new PostSaved(901L));
		this.events.publishEvent(new PostSaved(902L));
		awaitIdle();
		assertThat(counts()).isEmpty();
	}

	@Test
	void recordsNothingForAPostDeletedBeforeItWasProcessed() {
		this.events.publishEvent(new PostSaved(4040L));
		this.events.publishEvent(new PostDeleted(4040L));
		awaitIdle();
		assertThat(counts()).isEmpty();
	}

	@Test
	void makesTheSameNewTagOnceWhenSeveralPostsCreateItAtTheSameTime() throws Exception {
		int threads = 4;
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService pool = Executors.newFixedThreadPool(threads);
		try {
			List<Future<Long>> ids = Stream.generate(() -> (Callable<Long>) () -> {
				start.await();
				return this.creator.idOf("race", "Race");
			}).limit(threads).map(pool::submit).toList();
			start.countDown();
			assertThat(ids.stream().map(this::resultOf).distinct()).hasSize(1);
		}
		finally {
			pool.shutdownNow();
		}
		assertThat(counts()).containsExactlyInAnyOrderEntriesOf(Map.of("Race", 0));
	}

	private Long resultOf(Future<Long> future) {
		try {
			return future.get();
		}
		catch (Exception ex) {
			throw new IllegalStateException(ex);
		}
	}

}
