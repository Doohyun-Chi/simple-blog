package com.simpleblog;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.simpleblog.entity.BlogUser;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.service.UserService;
import com.simpleblog.service.UserSettingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** The write tools create_post and update_post of be/mcpapispec.yaml against H2, with their rules and refusals. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class McpPostWriteTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserService userService;

	@Autowired
	private UserSettingService settingService;

	@Autowired
	private PostRepository postRepository;

	private McpTestClient client;

	private BlogUser owner;

	@BeforeEach
	void issueKey() {
		this.owner = this.userService.registration("owner@example.com", "google");
		this.client = new McpTestClient(this.mockMvc,
				this.settingService.renewAccessKey(this.owner.id()).mcpAccessKey());
	}

	@Test
	void writesADraftAndReadsListsAndSearchesIt() throws Exception {
		client.call("create_post", "{\"title\": \"From MCP\", \"slug\": \"from-mcp\", \"content\": \"Hello **MCP**\", \"hashTags\": \"mcp\"}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.slug").value("from-mcp"))
			.andExpect(jsonPath("$.result.structuredContent.content").doesNotExist());
		client.call("read_post", "{\"slug\": \"from-mcp\"}")
			.andExpect(jsonPath("$.result.structuredContent.content").value("Hello **MCP**"))
			.andExpect(jsonPath("$.result.structuredContent.hashTags").value("mcp"))
			.andExpect(jsonPath("$.result.content[0].type").value("text"));
		client.call("list_posts", "{}").andExpect(jsonPath("$.result.structuredContent.posts[0].slug").value("from-mcp"));
		client.call("search_posts", "{\"query\": \"FROM mcp\"}").andExpect(jsonPath("$.result.structuredContent.posts.length()").value(1));
		client.call("search_posts", "{\"query\": \"nothing like it\"}").andExpect(jsonPath("$.result.structuredContent.posts.length()").value(0));
	}

	@Test
	void reportsAFailureOfAWriteAsAnErrorResult() throws Exception {
		String post = "{\"title\": \"T\", \"slug\": \"same\", \"content\": \"c\"}";
		client.call("create_post", post).andExpect(jsonPath("$.result.isError").value(false));
		client.call("create_post", post).andExpect(status().isOk()).andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("same")));
		client.call("create_post", "{\"title\": \"T\", \"slug\": \"bad slug\", \"content\": \"c\"}").andExpect(jsonPath("$.result.isError").value(true));
		client.call("read_post", "{\"slug\": \"missing\"}").andExpect(jsonPath("$.result.isError").value(true));
	}

	@Test
	void changesOnlyTheGivenFieldsOfADraft() throws Exception {
		client.call("create_post", "{\"title\": \"Old\", \"slug\": \"changing\", \"content\": \"keep me\", \"hashTags\": \"x\"}");
		client.call("update_post", "{\"slug\": \"changing\", \"baseVersion\": 0, \"title\": \"New\", \"newSlug\": \"changed\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.slug").value("changed"))
			.andExpect(jsonPath("$.result.structuredContent.version").value(1))
			.andExpect(jsonPath("$.result.structuredContent.content").doesNotExist());
		client.call("read_post", "{\"slug\": \"changed\"}")
			.andExpect(jsonPath("$.result.structuredContent.title").value("New"))
			.andExpect(jsonPath("$.result.structuredContent.content").value("keep me"))
			.andExpect(jsonPath("$.result.structuredContent.hashTags").value("x"))
			.andExpect(jsonPath("$.result.structuredContent.status").value("draft"));
		client.call("update_post", "{\"slug\": \"changed\", \"baseVersion\": 1, \"hashTags\": \"\"}")
			.andExpect(jsonPath("$.result.structuredContent.hashTags").value(""));
	}

	@Test
	void readsTheVersionAndRefusesAnUpdateOfAnOtherVersion() throws Exception {
		client.call("create_post", "{\"title\": \"T\", \"slug\": \"versioned\", \"content\": \"v0\"}");
		client.call("read_post", "{\"slug\": \"versioned\"}").andExpect(jsonPath("$.result.structuredContent.version").value(0));
		client.call("update_post", "{\"slug\": \"versioned\", \"baseVersion\": 0, \"content\": \"v1\"}")
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(jsonPath("$.result.structuredContent.version").value(1));
		client.call("update_post", "{\"slug\": \"versioned\", \"baseVersion\": 0, \"content\": \"stale\"}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("version 1")));
		client.call("read_post", "{\"slug\": \"versioned\"}").andExpect(jsonPath("$.result.structuredContent.content").value("v1"));
	}

	@Test
	void needsABaseVersionOfTheRightTypeToUpdate() throws Exception {
		client.call("create_post", "{\"title\": \"T\", \"slug\": \"needs-base\", \"content\": \"v0\"}");
		client.call("update_post", "{\"slug\": \"needs-base\", \"content\": \"x\"}").andExpect(jsonPath("$.error.code").value(-32602));
		client.call("update_post", "{\"slug\": \"needs-base\", \"baseVersion\": \"0\", \"content\": \"x\"}")
			.andExpect(jsonPath("$.error.code").value(-32602));
		client.call("update_post", "{\"slug\": \"needs-base\", \"baseVersion\": -1, \"content\": \"x\"}")
			.andExpect(jsonPath("$.error.code").value(-32602));
	}

	@Test
	void changesNoPostThatIsPublishedOrAnotherUsers() throws Exception {
		McpFixtures.savePost(this.postRepository, this.owner.id(), "mine-published", PostStatus.PUBLISH);
		McpFixtures.savePost(this.postRepository, 102, "theirs-published", PostStatus.PUBLISH);
		McpFixtures.savePost(this.postRepository, 102, "theirs-draft", PostStatus.DRAFT);
		client.call("update_post", "{\"slug\": \"mine-published\", \"baseVersion\": 0, \"title\": \"x\"}")
			.andExpect(jsonPath("$.result.isError").value(true))
			.andExpect(jsonPath("$.result.content[0].text").value(org.hamcrest.Matchers.containsString("draft")));
		client.call("update_post", "{\"slug\": \"theirs-published\", \"baseVersion\": 0, \"title\": \"x\"}")
			.andExpect(jsonPath("$.result.isError").value(true));
		client.call("update_post", "{\"slug\": \"theirs-draft\", \"baseVersion\": 0, \"title\": \"x\"}")
			.andExpect(jsonPath("$.result.isError").value(true));
		client.call("read_post", "{\"slug\": \"mine-published\"}")
			.andExpect(jsonPath("$.result.structuredContent.title").value("T mine-published"));
	}

	@Test
	void showsNoDraftOfAnotherUser() throws Exception {
		McpFixtures.savePost(this.postRepository, 102, "theirs-draft", PostStatus.DRAFT);
		McpFixtures.savePost(this.postRepository, 102, "theirs-published", PostStatus.PUBLISH);
		client.call("read_post", "{\"slug\": \"theirs-draft\"}").andExpect(jsonPath("$.result.isError").value(true));
		client.call("read_post", "{\"slug\": \"theirs-published\"}").andExpect(jsonPath("$.result.isError").value(false));
		client.call("list_posts", "{}").andExpect(jsonPath("$.result.structuredContent.posts.length()").value(1))
			.andExpect(jsonPath("$.result.structuredContent.posts[0].slug").value("theirs-published"));
	}

}
