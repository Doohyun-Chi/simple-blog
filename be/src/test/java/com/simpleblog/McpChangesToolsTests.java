package com.simpleblog;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.simpleblog.component.PostHistoryStore;
import com.simpleblog.dto.PostBackup;
import com.simpleblog.entity.BlogUser;
import com.simpleblog.entity.Post;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.service.UserService;
import com.simpleblog.service.UserSettingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** read_post_changes and read_post_decisions over H2, with a history that each test saves itself (see BackupProcessor). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class McpChangesToolsTests {

	@TempDir
	static Path directory;

	@DynamicPropertySource
	static void storage(DynamicPropertyRegistry registry) {
		registry.add("simpleblog.history.directory", () -> directory.resolve("history").toString());
	}

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserService userService;

	@Autowired
	private UserSettingService settingService;

	@Autowired
	private PostRepository postRepository;

	@Autowired
	private PostHistoryStore historyStore;

	private McpTestClient client;

	private BlogUser owner;

	@BeforeEach
	void issueKey() {
		this.owner = this.userService.registration("owner@example.com", "google");
		this.client = new McpTestClient(this.mockMvc,
				this.settingService.renewAccessKey(this.owner.id()).mcpAccessKey());
	}

	private static final String TWO_SECTIONS = "# Title\n\n## Log\n\nold log\n\n## Keep\n\nkeep\n";
	private static String json(String text) {
		return text.replace("\n", "\\n");
	}

	private void keepCurrentVersion(String slug) {
		Post post = this.postRepository.post(slug).orElseThrow();
		this.historyStore.saveIfAbsent(post.id(), PostBackup.from(post));
	}

	@Test
	void readsOnlyTheSectionsThatChangedSinceAVersion() throws Exception {
		client.call("create_post", "{\"title\": \"Changes\", \"slug\": \"changes\", \"content\": \"" + json(TWO_SECTIONS) + "\"}");
		keepCurrentVersion("changes");
		client.call("update_post_section", "{\"slug\": \"changes\", \"baseVersion\": 0, \"heading\": \"## Log\", \"mode\": \"replace\", "
				+ "\"content\": \"new log\"}").andExpect(jsonPath("$.result.isError").value(false));
		keepCurrentVersion("changes");
		client.call("update_post_section", "{\"slug\": \"changes\", \"baseVersion\": 1, \"heading\": \"## Keep\", \"mode\": \"append\", "
				+ "\"content\": \"more\"}").andExpect(jsonPath("$.result.isError").value(false));
		client.call("read_post_changes", "{\"slug\": \"changes\", \"sinceVersion\": 0}")
			.andExpect(jsonPath("$.result.structuredContent.version").value(2))
			.andExpect(jsonPath("$.result.structuredContent.from").value(0))
			.andExpect(jsonPath("$.result.structuredContent.structureChanged").value(false))
			.andExpect(jsonPath("$.result.structuredContent.changes.length()").value(2))
			.andExpect(jsonPath("$.result.structuredContent.changes[0].heading").value("## Log"))
			.andExpect(jsonPath("$.result.structuredContent.changes[0].change").value("changed"))
			.andExpect(jsonPath("$.result.structuredContent.changes[0].content").value(org.hamcrest.Matchers.containsString("new log")))
			.andExpect(jsonPath("$.result.structuredContent.changes[0].diagrams").isArray());
		client.call("read_post_changes", "{\"slug\": \"changes\", \"sinceVersion\": 1}")
			.andExpect(jsonPath("$.result.structuredContent.from").value(1))
			.andExpect(jsonPath("$.result.structuredContent.changes.length()").value(1))
			.andExpect(jsonPath("$.result.structuredContent.changes[0].heading").value("## Keep"));
		client.call("read_post_changes", "{\"slug\": \"changes\", \"sinceVersion\": 2}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.changes.length()").value(0));
		client.call("read_post_changes", "{\"slug\": \"changes\", \"sinceVersion\": 3}").andExpect(jsonPath("$.result.isError").value(true));
		client.call("read_post_changes", "{\"slug\": \"missing\", \"sinceVersion\": 0}").andExpect(jsonPath("$.result.isError").value(true));
		client.call("read_post_changes", "{\"slug\": \"changes\"}").andExpect(jsonPath("$.error.code").value(-32602));
	}

	@Test
	void refusesASinceVersionWithNoSavedVersionAtOrBelowIt() throws Exception {
		client.call("create_post", "{\"title\": \"T\", \"slug\": \"unkept\", \"content\": \"v0\"}");
		client.call("update_post", "{\"slug\": \"unkept\", \"baseVersion\": 0, \"content\": \"v1\"}");
		client.call("read_post_changes", "{\"slug\": \"unkept\", \"sinceVersion\": 0}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("read_post_section_structure")));
	}

	@Test
	void reportsAChangeOfTheHeadingsAsStructureChanged() throws Exception {
		client.call("create_post", "{\"title\": \"Structure\", \"slug\": \"structure\", \"content\": \"" + json(TWO_SECTIONS) + "\"}");
		keepCurrentVersion("structure");
		client.call("update_post", "{\"slug\": \"structure\", \"baseVersion\": 0, \"content\": \"" + json(TWO_SECTIONS + "## Extra\n\nx\n") + "\"}")
			.andExpect(jsonPath("$.result.isError").value(false));
		client.call("read_post_changes", "{\"slug\": \"structure\", \"sinceVersion\": 0}")
			.andExpect(jsonPath("$.result.structuredContent.structureChanged").value(true))
			.andExpect(jsonPath("$.result.structuredContent.changes[0].heading").value("## Extra"))
			.andExpect(jsonPath("$.result.structuredContent.changes[0].change").value("added"));
	}

	@Test
	void pointsAStaleWriteAtReadPostChanges() throws Exception {
		client.call("create_post", "{\"title\": \"T\", \"slug\": \"stale-hint\", \"content\": \"v0\"}");
		client.call("update_post", "{\"slug\": \"stale-hint\", \"baseVersion\": 0, \"content\": \"v1\"}");
		client.call("update_post", "{\"slug\": \"stale-hint\", \"baseVersion\": 0, \"content\": \"stale\"}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("read_post_changes")));
	}

	private static final String DECISIONS = "# Log\\n\\n## Decision Log\\n\\n| # | 날짜 | 질문 | 결정 | 근거 |\\n"
			+ "| - | ---- | ---- | ---- | ---- |\\n| 2 | 2026-12-02 | Q2 | D2 | R2 |\\n"
			+ "| ~~3~~ | 2026-12-03 | Q3 | D3 | R3 |\\n| 5 | 2026-12-05 | Q5 | D5 | R5 |\\n\\nafter\\n";
	@Test
	void readsTheDecisionRowsByIdOrFromAnId() throws Exception {
		client.call("create_post", "{\"title\": \"D\", \"slug\": \"decisions\", \"content\": \"" + DECISIONS + "\"}");
		client.call("read_post_decisions", "{\"slug\": \"decisions\", \"ids\": [3, 4]}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.heading").value("## Decision Log"))
			.andExpect(jsonPath("$.result.structuredContent.header").value(org.hamcrest.Matchers.containsString("| - | ---- |")))
			.andExpect(jsonPath("$.result.structuredContent.rows.length()").value(1))
			.andExpect(jsonPath("$.result.structuredContent.rows[0].id").value(3))
			.andExpect(jsonPath("$.result.structuredContent.rows[0].row").value(org.hamcrest.Matchers.containsString("~~3~~")))
			.andExpect(jsonPath("$.result.structuredContent.missing[0]").value(4));
		client.call("read_post_decisions", "{\"slug\": \"decisions\", \"fromId\": 3}")
			.andExpect(jsonPath("$.result.structuredContent.rows.length()").value(2))
			.andExpect(jsonPath("$.result.structuredContent.rows[1].id").value(5))
			.andExpect(jsonPath("$.result.structuredContent.missing.length()").value(0));
	}

	@Test
	void acceptsUpToOneHundredIdsOfDecisionRows() throws Exception {
		client.call("create_post", "{\"title\": \"D\", \"slug\": \"decisions\", \"content\": \"" + DECISIONS + "\"}");
		client.call("read_post_decisions", "{\"slug\": \"decisions\", \"ids\": " + idsFrom(1, 100) + "}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.rows.length()").value(3))
			.andExpect(jsonPath("$.result.structuredContent.missing.length()").value(97));
		client.call("read_post_decisions", "{\"slug\": \"decisions\", \"ids\": " + idsFrom(1, 101) + "}")
			.andExpect(jsonPath("$.error.code").value(-32602));
	}

	/** A JSON array of the numbers from first to last, both included. */
	private static String idsFrom(int first, int last) {
		return IntStream.rangeClosed(first, last).mapToObj(String::valueOf).collect(Collectors.joining(", ", "[", "]"));
	}

	@Test
	void needsExactlyOneOfIdsAndFromIdAndADecisionLog() throws Exception {
		client.call("create_post", "{\"title\": \"D\", \"slug\": \"decisions\", \"content\": \"" + DECISIONS + "\"}");
		client.call("read_post_decisions", "{\"slug\": \"decisions\"}").andExpect(jsonPath("$.error.code").value(-32602));
		client.call("read_post_decisions", "{\"slug\": \"decisions\", \"ids\": [2], \"fromId\": 2}").andExpect(jsonPath("$.error.code").value(-32602));
		client.call("create_post", "{\"title\": \"N\", \"slug\": \"no-log\", \"content\": \"just text\"}");
		client.call("read_post_decisions", "{\"slug\": \"no-log\", \"ids\": [1]}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("Decision Log")));
	}

}
