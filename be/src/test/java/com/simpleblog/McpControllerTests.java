package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** POST /mcp/v1 of be/mcpapispec.yaml against H2: the key, the protocol and the six tools. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class McpControllerTests {

	private static final String MCP = "/mcp/v1";

	private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0 };

	@TempDir
	static Path directory;

	@DynamicPropertySource
	static void storage(DynamicPropertyRegistry registry) {
		registry.add("simpleblog.media.directory", () -> directory.toString());
	}

	@Autowired
	private MediaService mediaService;

	private static final String DIAGRAM = """
			<mxfile><diagram name="흐름"><mxGraphModel><root>
			<mxCell id="0"/><mxCell id="1" parent="0"/>
			<mxCell id="2" value="Client" vertex="1" parent="1"/><mxCell id="3" value="API" vertex="1" parent="1"/>
			<mxCell id="4" value="HTTPS" edge="1" parent="1" source="2" target="3"/>
			</root></mxGraphModel></diagram></mxfile>""";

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

	private BlogUser owner;

	private String key;

	@BeforeEach
	void issueKey() {
		this.owner = this.userService.registration("owner@example.com", "google");
		this.key = this.settingService.renewAccessKey(this.owner.id()).mcpAccessKey();
	}

	private ResultActions rpc(String key, String body) throws Exception {
		var request = post(MCP).contentType(MediaType.APPLICATION_JSON).content(body);
		return this.mockMvc.perform(key == null ? request : request.header(HttpHeaders.AUTHORIZATION, "Bearer " + key));
	}

	private ResultActions call(String tool, String arguments) throws Exception {
		return rpc(this.key, """
				{"jsonrpc": "2.0", "id": 1, "method": "tools/call", "params": {"name": "%s", "arguments": %s}}""".formatted(tool, arguments));
	}

	private void savePost(long authorId, String slug, PostStatus status) {
		Post post = Post.draftOf(authorId, "T " + slug, slug, "body of " + slug, "a,b", PostSource.EDITOR,
				LocalDateTime.of(2026, 11, 1, 0, 0));
		post.moveTo(status, LocalDateTime.of(2026, 11, 1, 0, 0));
		this.postRepository.save(post);
	}

	@Test
	void refusesACallWithoutACurrentKey() throws Exception {
		String ping = "{\"jsonrpc\": \"2.0\", \"id\": 1, \"method\": \"ping\"}";
		rpc(null, ping).andExpect(status().isUnauthorized()).andExpect(header().string("WWW-Authenticate", "Bearer"));
		rpc("not-a-key", ping).andExpect(status().isUnauthorized());
		this.mockMvc.perform(post(MCP).contentType(MediaType.APPLICATION_JSON).content(ping).header(HttpHeaders.AUTHORIZATION, "Basic abc"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void stopsWorkingWhenTheKeyIsRenewed() throws Exception {
		String ping = "{\"jsonrpc\": \"2.0\", \"id\": 1, \"method\": \"ping\"}";
		rpc(this.key, ping).andExpect(status().isOk());
		this.settingService.renewAccessKey(this.owner.id());
		rpc(this.key, ping).andExpect(status().isUnauthorized());
	}

	@Test
	void refusesAnOriginThatIsNotAllowed() throws Exception {
		this.mockMvc.perform(post(MCP).contentType(MediaType.APPLICATION_JSON).header(HttpHeaders.ORIGIN, "http://evil.example")
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + this.key).content("{\"jsonrpc\": \"2.0\", \"id\": 1, \"method\": \"ping\"}"))
			.andExpect(status().isForbidden());
	}

	@Test
	void answersTheHandshakePingAndTheListOfTools() throws Exception {
		rpc(this.key, "{\"jsonrpc\": \"2.0\", \"id\": \"a\", \"method\": \"initialize\", \"params\": {\"protocolVersion\": \"1999-01-01\"}}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value("a"))
			.andExpect(jsonPath("$.result.protocolVersion").value("2025-06-18"))
			.andExpect(jsonPath("$.result.capabilities.tools.listChanged").value(false))
			.andExpect(jsonPath("$.result.serverInfo.name").value("simple-blog"));
		rpc(this.key, "{\"jsonrpc\": \"2.0\", \"id\": 2, \"method\": \"ping\"}").andExpect(status().isOk())
			.andExpect(jsonPath("$.result").isEmpty());
		rpc(this.key, "{\"jsonrpc\": \"2.0\", \"id\": 3, \"method\": \"tools/list\"}").andExpect(status().isOk())
			.andExpect(jsonPath("$.result.tools.length()").value(10))
			.andExpect(jsonPath("$.result.tools[0].name").value("list_posts"))
			.andExpect(jsonPath("$.result.tools[3].name").value("read_media_source"))
			.andExpect(jsonPath("$.result.tools[3].annotations.readOnlyHint").value(true))
			.andExpect(jsonPath("$.result.tools[5].name").value("update_post"))
			.andExpect(jsonPath("$.result.tools[6].name").value("list_templates"))
			.andExpect(jsonPath("$.result.tools[6].annotations.readOnlyHint").value(true))
			.andExpect(jsonPath("$.result.tools[7].name").value("read_post_section_structure"))
			.andExpect(jsonPath("$.result.tools[8].annotations.readOnlyHint").value(true))
			.andExpect(jsonPath("$.result.tools[9].name").value("update_post_section"))
			.andExpect(jsonPath("$.result.tools[9].annotations.readOnlyHint").value(false));
	}

	@Test
	void acceptsANotificationWithoutAnAnswer() throws Exception {
		rpc(this.key, "{\"jsonrpc\": \"2.0\", \"method\": \"notifications/initialized\"}").andExpect(status().isAccepted());
	}

	@Test
	void answersJsonRpcErrorsForWhatItCannotRead() throws Exception {
		rpc(this.key, "{\"jsonrpc\": \"2.0\", \"id\": 5, \"method\": \"nope\"}").andExpect(status().isOk())
			.andExpect(jsonPath("$.error.code").value(-32601));
		rpc(this.key, "[{\"jsonrpc\": \"2.0\", \"id\": 1, \"method\": \"ping\"}]").andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.code").value(-32600));
		rpc(this.key, "{\"jsonrpc\": \"1.0\", \"id\": 1, \"method\": \"ping\"}").andExpect(status().isBadRequest());
		rpc(this.key, "{oops").andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value(-32700))
			.andExpect(jsonPath("$.id").isEmpty());
	}

	@Test
	void refusesAGetAndABodyThatIsNotJson() throws Exception {
		this.mockMvc.perform(get(MCP).header(HttpHeaders.AUTHORIZATION, "Bearer " + this.key)).andExpect(status().isMethodNotAllowed());
		this.mockMvc.perform(post(MCP).contentType(MediaType.TEXT_PLAIN).content("x").header(HttpHeaders.AUTHORIZATION, "Bearer " + this.key))
			.andExpect(status().isUnsupportedMediaType());
	}

	@Test
	void writesADraftAndReadsListsAndSearchesIt() throws Exception {
		call("create_post", "{\"title\": \"From MCP\", \"slug\": \"from-mcp\", \"content\": \"Hello **MCP**\", \"hashTags\": \"mcp\"}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.slug").value("from-mcp"))
			.andExpect(jsonPath("$.result.structuredContent.status").value("draft"));
		call("read_post", "{\"slug\": \"from-mcp\"}")
			.andExpect(jsonPath("$.result.structuredContent.content").value("Hello **MCP**"))
			.andExpect(jsonPath("$.result.structuredContent.hashTags").value("mcp"))
			.andExpect(jsonPath("$.result.content[0].type").value("text"));
		call("list_posts", "{}").andExpect(jsonPath("$.result.structuredContent.posts[0].slug").value("from-mcp"));
		call("search_posts", "{\"query\": \"FROM mcp\"}").andExpect(jsonPath("$.result.structuredContent.posts.length()").value(1));
		call("search_posts", "{\"query\": \"nothing like it\"}").andExpect(jsonPath("$.result.structuredContent.posts.length()").value(0));
	}

	@Test
	void reportsAFailureOfAWriteAsAnErrorResult() throws Exception {
		String post = "{\"title\": \"T\", \"slug\": \"same\", \"content\": \"c\"}";
		call("create_post", post).andExpect(jsonPath("$.result.isError").value(false));
		call("create_post", post).andExpect(status().isOk()).andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("same")));
		call("create_post", "{\"title\": \"T\", \"slug\": \"bad slug\", \"content\": \"c\"}").andExpect(jsonPath("$.result.isError").value(true));
		call("read_post", "{\"slug\": \"missing\"}").andExpect(jsonPath("$.result.isError").value(true));
	}

	@Test
	void changesOnlyTheGivenFieldsOfADraft() throws Exception {
		call("create_post", "{\"title\": \"Old\", \"slug\": \"changing\", \"content\": \"keep me\", \"hashTags\": \"x\"}");
		call("update_post", "{\"slug\": \"changing\", \"baseVersion\": 0, \"title\": \"New\", \"newSlug\": \"changed\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.title").value("New"))
			.andExpect(jsonPath("$.result.structuredContent.slug").value("changed"))
			.andExpect(jsonPath("$.result.structuredContent.content").value("keep me"))
			.andExpect(jsonPath("$.result.structuredContent.hashTags").value("x"))
			.andExpect(jsonPath("$.result.structuredContent.status").value("draft"));
		call("update_post", "{\"slug\": \"changed\", \"baseVersion\": 1, \"hashTags\": \"\"}")
			.andExpect(jsonPath("$.result.structuredContent.hashTags").value(""));
	}

	@Test
	void readsTheVersionAndRefusesAnUpdateOfAnOtherVersion() throws Exception {
		call("create_post", "{\"title\": \"T\", \"slug\": \"versioned\", \"content\": \"v0\"}");
		call("read_post", "{\"slug\": \"versioned\"}").andExpect(jsonPath("$.result.structuredContent.version").value(0));
		call("update_post", "{\"slug\": \"versioned\", \"baseVersion\": 0, \"content\": \"v1\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.version").value(1));
		call("update_post", "{\"slug\": \"versioned\", \"baseVersion\": 0, \"content\": \"stale\"}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("version 1")));
		call("read_post", "{\"slug\": \"versioned\"}").andExpect(jsonPath("$.result.structuredContent.content").value("v1"));
	}

	@Test
	void needsABaseVersionOfTheRightTypeToUpdate() throws Exception {
		call("create_post", "{\"title\": \"T\", \"slug\": \"needs-base\", \"content\": \"v0\"}");
		call("update_post", "{\"slug\": \"needs-base\", \"content\": \"x\"}").andExpect(jsonPath("$.error.code").value(-32602));
		call("update_post", "{\"slug\": \"needs-base\", \"baseVersion\": \"0\", \"content\": \"x\"}")
			.andExpect(jsonPath("$.error.code").value(-32602));
		call("update_post", "{\"slug\": \"needs-base\", \"baseVersion\": -1, \"content\": \"x\"}")
			.andExpect(jsonPath("$.error.code").value(-32602));
	}

	@Test
	void changesNoPostThatIsPublishedOrAnotherUsers() throws Exception {
		savePost(this.owner.id(), "mine-published", PostStatus.PUBLISH);
		savePost(102, "theirs-published", PostStatus.PUBLISH);
		savePost(102, "theirs-draft", PostStatus.DRAFT);
		call("update_post", "{\"slug\": \"mine-published\", \"baseVersion\": 0, \"title\": \"x\"}").andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("draft")));
		call("update_post", "{\"slug\": \"theirs-published\", \"baseVersion\": 0, \"title\": \"x\"}").andExpect(jsonPath("$.result.isError").value(true));
		call("update_post", "{\"slug\": \"theirs-draft\", \"baseVersion\": 0, \"title\": \"x\"}").andExpect(jsonPath("$.result.isError").value(true));
		call("read_post", "{\"slug\": \"mine-published\"}").andExpect(jsonPath("$.result.structuredContent.title").value("T mine-published"));
	}

	@Test
	void showsNoDraftOfAnotherUser() throws Exception {
		savePost(102, "theirs-draft", PostStatus.DRAFT);
		savePost(102, "theirs-published", PostStatus.PUBLISH);
		call("read_post", "{\"slug\": \"theirs-draft\"}").andExpect(jsonPath("$.result.isError").value(true));
		call("read_post", "{\"slug\": \"theirs-published\"}").andExpect(jsonPath("$.result.isError").value(false));
		call("list_posts", "{}").andExpect(jsonPath("$.result.structuredContent.posts.length()").value(1))
			.andExpect(jsonPath("$.result.structuredContent.posts[0].slug").value("theirs-published"));
	}

	@Test
	void refusesCallsThatAreNotShapedRight() throws Exception {
		call("no_such_tool", "{}").andExpect(jsonPath("$.error.code").value(-32602));
		call("read_post", "{}").andExpect(jsonPath("$.error.code").value(-32602));
		call("read_post", "{\"slug\": 5}").andExpect(jsonPath("$.error.code").value(-32602));
		call("list_posts", "{\"limit\": 0}").andExpect(jsonPath("$.error.code").value(-32602));
		call("list_posts", "{\"limit\": 51}").andExpect(jsonPath("$.error.code").value(-32602));
		call("list_posts", "{\"limit\": \"5\"}").andExpect(jsonPath("$.error.code").value(-32602));
		call("list_posts", "[]").andExpect(jsonPath("$.error.code").value(-32602));
		rpc(this.key, "{\"jsonrpc\": \"2.0\", \"id\": 1, \"method\": \"tools/call\", \"params\": {}}")
			.andExpect(jsonPath("$.error.code").value(-32602));
	}

	@Test
	void readsTheSourceOfAnImageAndSaysWhenItHasNone() throws Exception {
		String diagram = DIAGRAM;
		this.mediaService.uploadImage(this.owner.id(), new ImageUpload("a.png", PNG, "content", "flow", false, diagram, "drawio"));
		this.mediaService.uploadImage(this.owner.id(), new ImageUpload("b.png", PNG, "internal", "photo", false, null, null));
		call("read_media_source", "{\"slug\": \"flow\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.slug").value("flow"))
			.andExpect(jsonPath("$.result.structuredContent.sourceType").value("drawio"))
			.andExpect(jsonPath("$.result.structuredContent.source").value(diagram));
		call("read_media_source", "{\"slug\": \"photo\"}").andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value("No image source has the slug: photo"));
		call("read_media_source", "{\"slug\": \"nothing\"}").andExpect(jsonPath("$.result.isError").value(true));
		call("read_media_source", "{}").andExpect(jsonPath("$.error.code").value(-32602));
	}

	@Test
	void readsAPostWithTheSimplifiedDiagramsItShows() throws Exception {
		this.mediaService.uploadImage(this.owner.id(), new ImageUpload("a.png", PNG, "content", "flow", false, DIAGRAM, "drawio"));
		this.mediaService.uploadImage(this.owner.id(), new ImageUpload("b.png", PNG, "internal", "photo", false, null, null));
		Post post = Post.draftOf(this.owner.id(), "With a diagram", "with-diagram",
				"![photo](https://api.example.com/public/api/v1/media/photo)\n![d](/public/api/v1/media/flow)\n![again](/public/api/v1/media/flow)",
				"", PostSource.EDITOR, LocalDateTime.of(2026, 11, 1, 0, 0));
		this.postRepository.save(post);
		call("read_post", "{\"slug\": \"with-diagram\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.diagrams.length()").value(1))
			.andExpect(jsonPath("$.result.structuredContent.diagrams[0].slug").value("flow"))
			.andExpect(jsonPath("$.result.structuredContent.diagrams[0].sourceType").value("drawio"))
			.andExpect(jsonPath("$.result.structuredContent.diagrams[0].simplified")
				.value(org.hamcrest.Matchers.containsString("<edge from=\"2\" id=\"4\" to=\"3\">HTTPS</edge>")));
		savePost(this.owner.id(), "plain", PostStatus.DRAFT);
		call("read_post", "{\"slug\": \"plain\"}").andExpect(jsonPath("$.result.structuredContent.diagrams.length()").value(0));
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
		call("list_templates", "{}").andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.templates.length()").value(2))
			.andExpect(jsonPath("$.result.structuredContent.templates[0].slug").value("template-mine"))
			.andExpect(jsonPath("$.result.structuredContent.templates[0].mine").value(true))
			.andExpect(jsonPath("$.result.structuredContent.templates[1].slug").value("template-open"))
			.andExpect(jsonPath("$.result.structuredContent.templates[1].purpose").value("for template-open"));
		call("read_post", "{\"slug\": \"template-open\"}").andExpect(jsonPath("$.result.structuredContent.type").value("template"))
			.andExpect(jsonPath("$.result.structuredContent.content").value("body of template-open"));
		call("read_post", "{\"slug\": \"template-secret\"}").andExpect(jsonPath("$.result.isError").value(true));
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
		call("read_post_section_structure", "{\"slug\": \"sectioned\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.version").value(0))
			.andExpect(jsonPath("$.result.structuredContent.content").doesNotExist())
			.andExpect(jsonPath("$.result.structuredContent.sections.length()").value(4))
			.andExpect(jsonPath("$.result.structuredContent.sections[1].heading").value("## Log"))
			.andExpect(jsonPath("$.result.structuredContent.sections[1].level").value(2))
			.andExpect(jsonPath("$.result.structuredContent.sections[1].length").value(27))
			.andExpect(jsonPath("$.result.structuredContent.sections[3].heading").value("### Deep"));
		call("read_post_section_structure", "{\"slug\": \"missing\"}").andExpect(jsonPath("$.result.isError").value(true));
		call("read_post_section_structure", "{}").andExpect(jsonPath("$.error.code").value(-32602));
	}

	@Test
	void readsOneSectionWithItsSubsections() throws Exception {
		saveSectioned("sectioned", PostStatus.DRAFT);
		call("read_post_section", "{\"slug\": \"sectioned\", \"heading\": \"## Other\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.version").value(0))
			.andExpect(jsonPath("$.result.structuredContent.heading").value("## Other"))
			.andExpect(jsonPath("$.result.structuredContent.content").value("## Other\n\ntext\n\n### Deep\n\nx\n"))
			.andExpect(jsonPath("$.result.structuredContent.diagrams.length()").value(0));
		call("read_post_section", "{\"slug\": \"sectioned\", \"heading\": \"## Nope\"}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("'## Log', '## Other'")));
		call("read_post_section", "{\"slug\": \"sectioned\"}").andExpect(jsonPath("$.error.code").value(-32602));
	}

	@Test
	void readsTheDiagramsOfTheSectionOnly() throws Exception {
		this.mediaService.uploadImage(this.owner.id(), new ImageUpload("a.png", PNG, "content", "flow", false, DIAGRAM, "drawio"));
		Post post = Post.draftOf(this.owner.id(), "T", "two-parts", "## One\n![d](/public/api/v1/media/flow)\n## Two\ntext\n", "",
				PostSource.EDITOR, LocalDateTime.of(2026, 11, 1, 0, 0));
		this.postRepository.save(post);
		call("read_post_section", "{\"slug\": \"two-parts\", \"heading\": \"## One\"}")
			.andExpect(jsonPath("$.result.structuredContent.diagrams.length()").value(1));
		call("read_post_section", "{\"slug\": \"two-parts\", \"heading\": \"## Two\"}")
			.andExpect(jsonPath("$.result.structuredContent.diagrams.length()").value(0));
	}

	@Test
	void appendsToASectionAndRaisesTheVersion() throws Exception {
		saveSectioned("sectioned", PostStatus.DRAFT);
		call("update_post_section", "{\"slug\": \"sectioned\", \"baseVersion\": 0, \"heading\": \"## Log\", \"mode\": \"append\", "
				+ "\"content\": \"| 2 |\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.slug").value("sectioned"))
			.andExpect(jsonPath("$.result.structuredContent.version").value(1))
			.andExpect(jsonPath("$.result.structuredContent.content").doesNotExist());
		call("read_post", "{\"slug\": \"sectioned\"}")
			.andExpect(jsonPath("$.result.structuredContent.content")
				.value("# Doc\n\n## Log\n\n| a |\n| - |\n| 1 |\n| 2 |\n\n## Other\n\ntext\n\n### Deep\n\nx\n"))
			.andExpect(jsonPath("$.result.structuredContent.title").value("T"))
			.andExpect(jsonPath("$.result.structuredContent.hashTags").value("a"));
		assertThat(this.postRepository.post("sectioned").orElseThrow().modifiedSource()).isEqualTo(PostSource.MCP);
	}

	@Test
	void replacesASectionKeepingItsSubsectionHeadings() throws Exception {
		saveSectioned("sectioned", PostStatus.DRAFT);
		call("update_post_section", "{\"slug\": \"sectioned\", \"baseVersion\": 0, \"heading\": \"## Other\", \"mode\": \"replace\", "
				+ "\"content\": \"\\nnew\\n\\n### Deep\\n\\ny\"}")
			.andExpect(jsonPath("$.result.isError").value(false));
		call("read_post_section", "{\"slug\": \"sectioned\", \"heading\": \"## Other\"}")
			.andExpect(jsonPath("$.result.structuredContent.content").value("## Other\n\nnew\n\n### Deep\n\ny\n"))
			.andExpect(jsonPath("$.result.structuredContent.version").value(1));
	}

	@Test
	void changesTheSubsectionsOfASectionWithReplaceAndAppend() throws Exception {
		saveSectioned("sectioned", PostStatus.DRAFT);
		String head = "{\"slug\": \"sectioned\", \"baseVersion\": %d, \"heading\": \"## Other\", ";
		call("update_post_section", head.formatted(0) + "\"mode\": \"replace\", \"content\": \"text\\n\\n### One\\n\\n#### Two\\n\\nx\"}")
			.andExpect(jsonPath("$.result.isError").value(false));
		call("update_post_section", head.formatted(1) + "\"mode\": \"append\", \"content\": \"### Three\\n\\ny\"}")
			.andExpect(jsonPath("$.result.isError").value(false));
		call("read_post_section", "{\"slug\": \"sectioned\", \"heading\": \"## Other\"}")
			.andExpect(jsonPath("$.result.structuredContent.content").value("## Other\ntext\n\n### One\n\n#### Two\n\nx\n### Three\n\ny\n"));
		call("read_post_section_structure", "{\"slug\": \"sectioned\"}")
			.andExpect(jsonPath("$.result.structuredContent.sections.length()").value(6));
	}

	@Test
	void renamesASectionAndKeepsItsBody() throws Exception {
		saveSectioned("sectioned", PostStatus.DRAFT);
		call("update_post_section", "{\"slug\": \"sectioned\", \"baseVersion\": 0, \"heading\": \"## Other\", \"newHeading\": \"## Flows  \", "
				+ "\"mode\": \"replace\", \"content\": \"\\ntext\\n\\n### Deep\\n\\nx\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.version").value(1));
		call("read_post", "{\"slug\": \"sectioned\"}")
			.andExpect(jsonPath("$.result.structuredContent.content").value(SECTIONED.replace("## Other", "## Flows")));
		call("read_post_section", "{\"slug\": \"sectioned\", \"heading\": \"## Other\"}").andExpect(jsonPath("$.result.isError").value(true));
	}

	@Test
	void refusesAnEditThatChangesTheStructureOutsideTheSection() throws Exception {
		saveSectioned("sectioned", PostStatus.DRAFT);
		String head = "{\"slug\": \"sectioned\", \"baseVersion\": 0, \"heading\": \"## Other\", ";
		call("update_post_section", head + "\"mode\": \"replace\", \"content\": \"a\\n## New\\n### Deep\"}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("update_post")));
		call("update_post_section", head + "\"mode\": \"replace\", \"content\": \"# Top\"}").andExpect(jsonPath("$.result.isError").value(true));
		call("update_post_section", head + "\"mode\": \"append\", \"content\": \"## More\"}").andExpect(jsonPath("$.result.isError").value(true));
		call("update_post_section", head.replace("## Other", "## Log") + "\"mode\": \"append\", \"content\": \"```\\nunclosed\"}")
			.andExpect(jsonPath("$.result.isError").value(true));
		call("update_post_section", head + "\"newHeading\": \"### Other\", \"mode\": \"append\", \"content\": \"x\"}")
			.andExpect(jsonPath("$.result.isError").value(true));
		call("update_post_section", head + "\"newHeading\": \"## Log\", \"mode\": \"append\", \"content\": \"x\"}")
			.andExpect(jsonPath("$.result.isError").value(true));
		call("update_post_section", head + "\"newHeading\": 3, \"mode\": \"append\", \"content\": \"x\"}")
			.andExpect(jsonPath("$.error.code").value(-32602));
		call("read_post", "{\"slug\": \"sectioned\"}").andExpect(jsonPath("$.result.structuredContent.version").value(0))
			.andExpect(jsonPath("$.result.structuredContent.content").value(SECTIONED));
	}

	@Test
	void refusesASectionEditOfAPublishedPostAnAnotherUsersOrAStaleVersion() throws Exception {
		saveSectioned("mine-published", PostStatus.PUBLISH);
		saveSectioned("fresh", PostStatus.DRAFT);
		String edit = "\"heading\": \"## Log\", \"mode\": \"append\", \"content\": \"x\"}";
		call("update_post_section", "{\"slug\": \"mine-published\", \"baseVersion\": 0, " + edit)
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("draft")));
		call("update_post_section", "{\"slug\": \"fresh\", \"baseVersion\": 0, " + edit).andExpect(jsonPath("$.result.isError").value(false));
		call("update_post_section", "{\"slug\": \"fresh\", \"baseVersion\": 0, " + edit).andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("version 1")));
		savePost(102, "theirs-draft", PostStatus.DRAFT);
		call("update_post_section", "{\"slug\": \"theirs-draft\", \"baseVersion\": 0, " + edit).andExpect(jsonPath("$.result.isError").value(true));
	}

	@Test
	void refusesAnUnknownNameAndAContentWithoutHeadings() throws Exception {
		savePost(this.owner.id(), "plain", PostStatus.DRAFT);
		String tail = "\"mode\": \"append\", \"content\": \"x\"}";
		call("update_post_section", "{\"slug\": \"plain\", \"baseVersion\": 0, \"heading\": \"## A\", " + tail)
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("update_post")));
		call("read_post_section_structure", "{\"slug\": \"plain\"}").andExpect(jsonPath("$.result.structuredContent.sections.length()").value(0));
		call("update_post_section", "{\"slug\": \"plain\", \"baseVersion\": 0, \"heading\": \"## A\", \"mode\": \"insert\", \"content\": \"x\"}")
			.andExpect(jsonPath("$.error.code").value(-32602));
		call("update_post_section", "{\"slug\": \"plain\", \"heading\": \"## A\", " + tail).andExpect(jsonPath("$.error.code").value(-32602));
	}

}
