package com.simpleblog;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.nio.file.Path;
import java.time.LocalDateTime;

import com.simpleblog.dto.ImageUpload;
import com.simpleblog.entity.BlogUser;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostSource;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.entity.PostTemplate;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.repository.PostTemplateRepository;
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

/** The read tools of the MCP server over H2 for the source of an image, the diagrams of a post and the templates. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class McpPostReadTests {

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
	private PostTemplateRepository templateRepository;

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

	@Test
	void readsTheSourceOfAnImageAndSaysWhenItHasNone() throws Exception {
		String diagram = McpFixtures.DIAGRAM;
		this.mediaService.uploadImage(this.owner.id(), new ImageUpload("a.png", McpFixtures.PNG, "content", "flow", false, diagram, "drawio"));
		this.mediaService.uploadImage(this.owner.id(), new ImageUpload("b.png", McpFixtures.PNG, "internal", "photo", false, null, null));
		client.call("read_media_source", "{\"slug\": \"flow\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.slug").value("flow"))
			.andExpect(jsonPath("$.result.structuredContent.sourceType").value("drawio"))
			.andExpect(jsonPath("$.result.structuredContent.source").value(diagram));
		client.call("read_media_source", "{\"slug\": \"photo\"}").andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value("No image source has the slug: photo"));
		client.call("read_media_source", "{\"slug\": \"nothing\"}").andExpect(jsonPath("$.result.isError").value(true));
		client.call("read_media_source", "{}").andExpect(jsonPath("$.error.code").value(-32602));
	}

	@Test
	void readsAPostWithTheSimplifiedDiagramsItShows() throws Exception {
		this.mediaService.uploadImage(this.owner.id(), new ImageUpload("a.png", McpFixtures.PNG, "content", "flow", false, McpFixtures.DIAGRAM, "drawio"));
		this.mediaService.uploadImage(this.owner.id(), new ImageUpload("b.png", McpFixtures.PNG, "internal", "photo", false, null, null));
		Post post = Post.draftOf(this.owner.id(), "With a diagram", "with-diagram",
				"![photo](https://api.example.com/public/api/v1/media/photo)\n![d](/public/api/v1/media/flow)\n![again](/public/api/v1/media/flow)",
				"", PostSource.EDITOR, LocalDateTime.of(2026, 11, 1, 0, 0));
		this.postRepository.save(post);
		client.call("read_post", "{\"slug\": \"with-diagram\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.diagrams.length()").value(1))
			.andExpect(jsonPath("$.result.structuredContent.diagrams[0].slug").value("flow"))
			.andExpect(jsonPath("$.result.structuredContent.diagrams[0].sourceType").value("drawio"))
			.andExpect(jsonPath("$.result.structuredContent.diagrams[0].simplified")
				.value(org.hamcrest.Matchers.containsString("<edge from=\"2\" id=\"4\" to=\"3\">HTTPS</edge>")));
		McpFixtures.savePost(this.postRepository, this.owner.id(), "plain", PostStatus.DRAFT);
		client.call("read_post", "{\"slug\": \"plain\"}").andExpect(jsonPath("$.result.structuredContent.diagrams.length()").value(0));
	}

	private void saveTemplate(long authorId, String slug, PostStatus status) {
		Post post = Post.templateOf(authorId, "Name " + slug, slug, "body of " + slug, "a", PostSource.EDITOR,
				LocalDateTime.of(2026, 11, 1, 0, 0));
		post.moveTo(status, LocalDateTime.of(2026, 11, 1, 0, 0));
		this.templateRepository.save(PostTemplate.of(this.postRepository.save(post), "Name " + slug, "for " + slug, null, null));
	}

	@Test
	void listsTheTemplatesTheUserMayWriteFromAndReadsOneLikeAPost() throws Exception {
		BlogUser other = this.userService.registration("other@example.com", "google");
		saveTemplate(this.owner.id(), "template-mine", PostStatus.DRAFT);
		saveTemplate(other.id(), "template-open", PostStatus.PUBLISH);
		saveTemplate(other.id(), "template-secret", PostStatus.DRAFT);
		client.call("list_templates", "{}").andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.templates.length()").value(2))
			.andExpect(jsonPath("$.result.structuredContent.templates[0].slug").value("template-mine"))
			.andExpect(jsonPath("$.result.structuredContent.templates[0].mine").value(true))
			.andExpect(jsonPath("$.result.structuredContent.templates[1].slug").value("template-open"))
			.andExpect(jsonPath("$.result.structuredContent.templates[1].purpose").value("for template-open"));
		client.call("read_post", "{\"slug\": \"template-open\"}").andExpect(jsonPath("$.result.structuredContent.type").value("template"))
			.andExpect(jsonPath("$.result.structuredContent.content").value("body of template-open"));
		client.call("read_post", "{\"slug\": \"template-secret\"}").andExpect(jsonPath("$.result.isError").value(true));
	}

}
