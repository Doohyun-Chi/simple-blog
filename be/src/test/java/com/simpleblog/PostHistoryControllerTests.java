package com.simpleblog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;

import com.simpleblog.component.PostHistoryStore;
import com.simpleblog.dto.PostBackup;
import com.simpleblog.entity.PostSource;
import com.simpleblog.entity.PostStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

/**
 * GET /public/api/v1/post/{slug}/history and its versions: the author sees every version, anyone else only those saved as publish,
 * and whoever cannot read the post cannot read its history. Post 1001 is a published post of user 1 whose history began as a draft;
 * 1002 is a draft of user 1. User 2 is someone else.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Sql(statements = """
		insert into tb_user (ID, EMAIL, PROVIDER, REGISTERED_DATE) values
		(1, 'owner@example.com', 'google', now()),
		(2, 'other@example.com', 'google', now());
		insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME, VERSION) values
		(1001, 'KPI', 'now', 'kpi', 'post', 'publish', 1, '2026-12-01 00:00:00', '2026-12-03 00:00:00', 3),
		(1002, 'Secret', 'draft', 'secret', 'post', 'draft', 1, '2026-12-01 00:00:00', '2026-12-03 00:00:00', 1);
		""")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, statements = """
		delete from tb_post;
		delete from tb_user;
		""")
class PostHistoryControllerTests {

	private static final String HISTORY = "/public/api/v1/post/{slug}/history";

	@TempDir
	static Path directory;

	@DynamicPropertySource
	static void storage(DynamicPropertyRegistry registry) {
		registry.add("simpleblog.history.directory", () -> directory.toString());
	}

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private PostHistoryStore store;

	@BeforeEach
	void keepTheVersions() throws Exception {
		keep(1001, 0, PostStatus.DRAFT, "Draft title", "2026-12-01T01:00:00Z");
		keep(1001, 1, PostStatus.PUBLISH, "First", "2026-12-02T01:00:00Z");
		keep(1001, 2, PostStatus.DRAFT, "Revising", "2026-12-03T01:00:00Z");
		keep(1001, 3, PostStatus.PUBLISH, "Second", "2026-12-04T01:00:00Z");
		keep(1002, 1, PostStatus.DRAFT, "Secret", "2026-12-03T01:00:00Z");
	}

	private void keep(long postId, long version, PostStatus status, String title, String saved) throws Exception {
		Path folder = directory.resolve(Long.toString(postId));
		Files.deleteIfExists(folder.resolve(version + "-" + status.code() + ".json"));
		PostBackup backup = new PostBackup(version, status, title, "kpi-" + version, "tag", "content of " + title, Instant.parse(saved),
				PostSource.EDITOR, null);
		this.store.saveIfAbsent(postId, backup);
		Files.setLastModifiedTime(folder.resolve(version + "-" + status.code() + ".json"), FileTime.from(Instant.parse(saved)));
	}

	@Test
	void listsEveryVersionToTheAuthorNewestFirst() throws Exception {
		this.mockMvc.perform(get(HISTORY, "kpi").with(TestUsers.signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.versions.length()").value(4))
			.andExpect(jsonPath("$.versions[0].version").value(3))
			.andExpect(jsonPath("$.versions[0].status").value("publish"))
			.andExpect(jsonPath("$.versions[0].saved").value("2026-12-04T10:00:00"))
			.andExpect(jsonPath("$.versions[1].version").value(2))
			.andExpect(jsonPath("$.versions[1].status").value("draft"))
			.andExpect(jsonPath("$.versions[3].version").value(0));
	}

	@Test
	void listsOnlyThePublishedVersionsToEveryoneElse() throws Exception {
		this.mockMvc.perform(get(HISTORY, "kpi").with(TestUsers.signedIn("other@example.com")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.versions.length()").value(2))
			.andExpect(jsonPath("$.versions[0].version").value(3))
			.andExpect(jsonPath("$.versions[1].version").value(1));
		this.mockMvc.perform(get(HISTORY, "kpi"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.versions.length()").value(2))
			.andExpect(jsonPath("$.versions[0].status").value("publish"))
			.andExpect(jsonPath("$.versions[1].status").value("publish"));
	}

	@Test
	void readsAVersionAsItWasSaved() throws Exception {
		this.mockMvc.perform(get(HISTORY + "/{version}", "kpi", 2).with(TestUsers.signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.version").value(2))
			.andExpect(jsonPath("$.status").value("draft"))
			.andExpect(jsonPath("$.title").value("Revising"))
			.andExpect(jsonPath("$.slug").value("kpi-2"))
			.andExpect(jsonPath("$.hashTags").value("tag"))
			.andExpect(jsonPath("$.content").value("content of Revising"))
			.andExpect(jsonPath("$.saved").value("2026-12-03T10:00:00"));
	}

	@Test
	void hidesTheVersionsSavedBeforePublishingFromEveryoneButTheAuthor() throws Exception {
		this.mockMvc.perform(get(HISTORY + "/{version}", "kpi", 1).with(TestUsers.signedIn("other@example.com")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.content").value("content of First"));
		this.mockMvc.perform(get(HISTORY + "/{version}", "kpi", 2).with(TestUsers.signedIn("other@example.com"))).andExpect(status().isNotFound());
		this.mockMvc.perform(get(HISTORY + "/{version}", "kpi", 0)).andExpect(status().isNotFound());
	}

	@Test
	void answersNotFoundForAVersionThePostNeverHadAndForAPostThatIsNotThere() throws Exception {
		this.mockMvc.perform(get(HISTORY + "/{version}", "kpi", 99).with(TestUsers.signedIn())).andExpect(status().isNotFound());
		this.mockMvc.perform(get(HISTORY, "nothing").with(TestUsers.signedIn())).andExpect(status().isNotFound());
		this.mockMvc.perform(get(HISTORY + "/{version}", "nothing", 1).with(TestUsers.signedIn())).andExpect(status().isNotFound());
	}

	@Test
	void showsNoHistoryOfAPostTheRequesterCannotRead() throws Exception {
		this.mockMvc.perform(get(HISTORY, "secret").with(TestUsers.signedIn("other@example.com"))).andExpect(status().isNotFound());
		this.mockMvc.perform(get(HISTORY, "secret")).andExpect(status().isNotFound());
		this.mockMvc.perform(get(HISTORY + "/{version}", "secret", 1)).andExpect(status().isNotFound());
		this.mockMvc.perform(get(HISTORY, "secret").with(TestUsers.signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.versions.length()").value(1));
	}

	@Test
	void answersAnEmptyListForAPostWithoutBackups() throws Exception {
		this.store.removeAll(1001);
		this.mockMvc.perform(get(HISTORY, "kpi").with(TestUsers.signedIn()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.versions.length()").value(0));
	}

}
