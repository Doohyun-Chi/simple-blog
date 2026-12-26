package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.nio.file.Path;
import java.time.LocalDateTime;

import com.simpleblog.dto.ImageUpload;
import com.simpleblog.entity.BlogUser;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostSource;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.service.MediaService;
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

/** The section tools (read_post_section_structure, read_post_section, update_post_section) over H2. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class McpSectionToolsTests {

	@TempDir
	static Path directory;

	@DynamicPropertySource
	static void storage(DynamicPropertyRegistry registry) {
		registry.add("simpleblog.media.directory", () -> directory.toString());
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
	private MediaService mediaService;

	private McpTestClient client;

	private BlogUser owner;

	@BeforeEach
	void issueKey() {
		this.owner = this.userService.registration("owner@example.com", "google");
		this.client = new McpTestClient(this.mockMvc,
				this.settingService.renewAccessKey(this.owner.id()).mcpAccessKey());
	}

	private static final String SECTIONED = "# Doc\n\n## Log\n\n| a |\n| - |\n| 1 |\n\n## Other\n\ntext\n\n### Deep\n\nx\n";
	private void saveSectioned(String slug, PostStatus status) {
		Post post = Post.draftOf(this.owner.id(), "T", slug, SECTIONED, "a", PostSource.EDITOR, LocalDateTime.of(2026, 11, 1, 0, 0));
		post.moveTo(status, LocalDateTime.of(2026, 11, 1, 0, 0));
		this.postRepository.save(post);
	}

	@Test
	void listsTheSectionsOfAPostWithoutItsContent() throws Exception {
		saveSectioned("sectioned", PostStatus.DRAFT);
		client.call("read_post_section_structure", "{\"slug\": \"sectioned\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.version").value(0))
			.andExpect(jsonPath("$.result.structuredContent.content").doesNotExist())
			.andExpect(jsonPath("$.result.structuredContent.sections.length()").value(4))
			.andExpect(jsonPath("$.result.structuredContent.sections[1].heading").value("## Log"))
			.andExpect(jsonPath("$.result.structuredContent.sections[1].level").value(2))
			.andExpect(jsonPath("$.result.structuredContent.sections[1].length").value(27))
			.andExpect(jsonPath("$.result.structuredContent.sections[3].heading").value("### Deep"));
		client.call("read_post_section_structure", "{\"slug\": \"missing\"}").andExpect(jsonPath("$.result.isError").value(true));
		client.call("read_post_section_structure", "{}").andExpect(jsonPath("$.error.code").value(-32602));
	}

	@Test
	void readsOneSectionWithItsSubsections() throws Exception {
		saveSectioned("sectioned", PostStatus.DRAFT);
		client.call("read_post_section", "{\"slug\": \"sectioned\", \"heading\": \"## Other\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.version").value(0))
			.andExpect(jsonPath("$.result.structuredContent.heading").value("## Other"))
			.andExpect(jsonPath("$.result.structuredContent.content").value("## Other\n\ntext\n\n### Deep\n\nx\n"))
			.andExpect(jsonPath("$.result.structuredContent.diagrams.length()").value(0));
		client.call("read_post_section", "{\"slug\": \"sectioned\", \"heading\": \"## Nope\"}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("'## Log', '## Other'")));
		client.call("read_post_section", "{\"slug\": \"sectioned\"}").andExpect(jsonPath("$.error.code").value(-32602));
	}

	@Test
	void readsTheDiagramsOfTheSectionOnly() throws Exception {
		this.mediaService.uploadImage(this.owner.id(), new ImageUpload("a.png", McpFixtures.PNG, "content", "flow", false, McpFixtures.DIAGRAM, "drawio"));
		Post post = Post.draftOf(this.owner.id(), "T", "two-parts", "## One\n![d](/public/api/v1/media/flow)\n## Two\ntext\n", "",
				PostSource.EDITOR, LocalDateTime.of(2026, 11, 1, 0, 0));
		this.postRepository.save(post);
		client.call("read_post_section", "{\"slug\": \"two-parts\", \"heading\": \"## One\"}")
			.andExpect(jsonPath("$.result.structuredContent.diagrams.length()").value(1));
		client.call("read_post_section", "{\"slug\": \"two-parts\", \"heading\": \"## Two\"}")
			.andExpect(jsonPath("$.result.structuredContent.diagrams.length()").value(0));
	}

	@Test
	void appendsToASectionAndRaisesTheVersion() throws Exception {
		saveSectioned("sectioned", PostStatus.DRAFT);
		client.call("update_post_section", "{\"slug\": \"sectioned\", \"baseVersion\": 0, \"heading\": \"## Log\", \"mode\": \"append\", "
				+ "\"content\": \"| 2 |\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.slug").value("sectioned"))
			.andExpect(jsonPath("$.result.structuredContent.version").value(1))
			.andExpect(jsonPath("$.result.structuredContent.content").doesNotExist());
		client.call("read_post", "{\"slug\": \"sectioned\"}")
			.andExpect(jsonPath("$.result.structuredContent.content")
				.value("# Doc\n\n## Log\n\n| a |\n| - |\n| 1 |\n| 2 |\n\n## Other\n\ntext\n\n### Deep\n\nx\n"))
			.andExpect(jsonPath("$.result.structuredContent.title").value("T"))
			.andExpect(jsonPath("$.result.structuredContent.hashTags").value("a"));
		assertThat(this.postRepository.post("sectioned").orElseThrow().modifiedSource()).isEqualTo(PostSource.MCP);
	}

	@Test
	void replacesASectionKeepingItsSubsectionHeadings() throws Exception {
		saveSectioned("sectioned", PostStatus.DRAFT);
		client.call("update_post_section", "{\"slug\": \"sectioned\", \"baseVersion\": 0, \"heading\": \"## Other\", \"mode\": \"replace\", "
				+ "\"content\": \"\\nnew\\n\\n### Deep\\n\\ny\"}")
			.andExpect(jsonPath("$.result.isError").value(false));
		client.call("read_post_section", "{\"slug\": \"sectioned\", \"heading\": \"## Other\"}")
			.andExpect(jsonPath("$.result.structuredContent.content").value("## Other\n\nnew\n\n### Deep\n\ny\n"))
			.andExpect(jsonPath("$.result.structuredContent.version").value(1));
	}

	@Test
	void changesTheSubsectionsOfASectionWithReplaceAndAppend() throws Exception {
		saveSectioned("sectioned", PostStatus.DRAFT);
		String head = "{\"slug\": \"sectioned\", \"baseVersion\": %d, \"heading\": \"## Other\", ";
		client.call("update_post_section", head.formatted(0) + "\"mode\": \"replace\", \"content\": \"text\\n\\n### One\\n\\n#### Two\\n\\nx\"}")
			.andExpect(jsonPath("$.result.isError").value(false));
		client.call("update_post_section", head.formatted(1) + "\"mode\": \"append\", \"content\": \"### Three\\n\\ny\"}")
			.andExpect(jsonPath("$.result.isError").value(false));
		client.call("read_post_section", "{\"slug\": \"sectioned\", \"heading\": \"## Other\"}")
			.andExpect(jsonPath("$.result.structuredContent.content").value("## Other\ntext\n\n### One\n\n#### Two\n\nx\n### Three\n\ny\n"));
		client.call("read_post_section_structure", "{\"slug\": \"sectioned\"}")
			.andExpect(jsonPath("$.result.structuredContent.sections.length()").value(6));
	}

	@Test
	void renamesASectionAndKeepsItsBody() throws Exception {
		saveSectioned("sectioned", PostStatus.DRAFT);
		client.call("update_post_section", "{\"slug\": \"sectioned\", \"baseVersion\": 0, \"heading\": \"## Other\", \"newHeading\": \"## Flows  \", "
				+ "\"mode\": \"replace\", \"content\": \"\\ntext\\n\\n### Deep\\n\\nx\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.version").value(1));
		client.call("read_post", "{\"slug\": \"sectioned\"}")
			.andExpect(jsonPath("$.result.structuredContent.content").value(SECTIONED.replace("## Other", "## Flows")));
		client.call("read_post_section", "{\"slug\": \"sectioned\", \"heading\": \"## Other\"}").andExpect(jsonPath("$.result.isError").value(true));
	}

	@Test
	void refusesAnEditThatChangesTheStructureOutsideTheSection() throws Exception {
		saveSectioned("sectioned", PostStatus.DRAFT);
		String head = "{\"slug\": \"sectioned\", \"baseVersion\": 0, \"heading\": \"## Other\", ";
		client.call("update_post_section", head + "\"mode\": \"replace\", \"content\": \"a\\n## New\\n### Deep\"}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("update_post")));
		client.call("update_post_section", head + "\"mode\": \"replace\", \"content\": \"# Top\"}").andExpect(jsonPath("$.result.isError").value(true));
		client.call("update_post_section", head + "\"mode\": \"append\", \"content\": \"## More\"}").andExpect(jsonPath("$.result.isError").value(true));
		client.call("update_post_section", head.replace("## Other", "## Log") + "\"mode\": \"append\", \"content\": \"```\\nunclosed\"}")
			.andExpect(jsonPath("$.result.isError").value(true));
		client.call("update_post_section", head + "\"newHeading\": \"### Other\", \"mode\": \"append\", \"content\": \"x\"}")
			.andExpect(jsonPath("$.result.isError").value(true));
		client.call("update_post_section", head + "\"newHeading\": \"## Log\", \"mode\": \"append\", \"content\": \"x\"}")
			.andExpect(jsonPath("$.result.isError").value(true));
		client.call("update_post_section", head + "\"newHeading\": 3, \"mode\": \"append\", \"content\": \"x\"}")
			.andExpect(jsonPath("$.error.code").value(-32602));
		client.call("read_post", "{\"slug\": \"sectioned\"}").andExpect(jsonPath("$.result.structuredContent.version").value(0))
			.andExpect(jsonPath("$.result.structuredContent.content").value(SECTIONED));
	}

	@Test
	void refusesASectionEditOfAPublishedPostAnAnotherUsersOrAStaleVersion() throws Exception {
		saveSectioned("mine-published", PostStatus.PUBLISH);
		saveSectioned("fresh", PostStatus.DRAFT);
		String edit = "\"heading\": \"## Log\", \"mode\": \"append\", \"content\": \"x\"}";
		client.call("update_post_section", "{\"slug\": \"mine-published\", \"baseVersion\": 0, " + edit)
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("draft")));
		client.call("update_post_section", "{\"slug\": \"fresh\", \"baseVersion\": 0, " + edit).andExpect(jsonPath("$.result.isError").value(false));
		client.call("update_post_section", "{\"slug\": \"fresh\", \"baseVersion\": 0, " + edit).andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("version 1")));
		McpFixtures.savePost(this.postRepository, 102, "theirs-draft", PostStatus.DRAFT);
		client.call("update_post_section", "{\"slug\": \"theirs-draft\", \"baseVersion\": 0, " + edit).andExpect(jsonPath("$.result.isError").value(true));
	}

	@Test
	void refusesAnUnknownNameAndAContentWithoutHeadings() throws Exception {
		McpFixtures.savePost(this.postRepository, this.owner.id(), "plain", PostStatus.DRAFT);
		String tail = "\"mode\": \"append\", \"content\": \"x\"}";
		client.call("update_post_section", "{\"slug\": \"plain\", \"baseVersion\": 0, \"heading\": \"## A\", " + tail)
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("update_post")));
		client.call("read_post_section_structure", "{\"slug\": \"plain\"}").andExpect(jsonPath("$.result.structuredContent.sections.length()").value(0));
		client.call("update_post_section", "{\"slug\": \"plain\", \"baseVersion\": 0, \"heading\": \"## A\", \"mode\": \"insert\", \"content\": \"x\"}")
			.andExpect(jsonPath("$.error.code").value(-32602));
		client.call("update_post_section", "{\"slug\": \"plain\", \"heading\": \"## A\", " + tail).andExpect(jsonPath("$.error.code").value(-32602));
	}

}
