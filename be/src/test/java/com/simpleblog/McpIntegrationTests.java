package com.simpleblog;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.simpleblog.entity.BlogUser;
import com.simpleblog.service.UserService;
import com.simpleblog.service.UserSettingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * The integrations through the MCP tools of be/mcpapispec.yaml: create_post connects them, an unknown one is invalid params, update_post
 * has no argument for them and keeps them, and read_post answers them to the author. Each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class McpIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserService userService;

	@Autowired
	private UserSettingService settingService;

	private McpTestClient client;

	@BeforeEach
	void issueKey() {
		BlogUser owner = this.userService.registration("owner@example.com", "google");
		this.client = new McpTestClient(this.mockMvc, this.settingService.renewAccessKey(owner.id()).mcpAccessKey());
	}

	@Test
	void createPostConnectsTheIntegrationAndReadPostAnswersIt() throws Exception {
		this.client.call("create_post", "{\"title\": \"Arch\", \"slug\": \"mcp-arch\", \"content\": \"c\", \"integrations\": [\"ARCHITECTURE\"]}")
			.andExpect(jsonPath("$.result.isError").value(false));
		this.client.call("read_post", "{\"slug\": \"mcp-arch\"}")
			.andExpect(jsonPath("$.result.structuredContent.integrations[0]").value("ARCHITECTURE"));
	}

	@Test
	void anUnknownIntegrationIsInvalidParams() throws Exception {
		this.client.call("create_post", "{\"title\": \"Arch\", \"slug\": \"mcp-bad\", \"content\": \"c\", \"integrations\": [\"JIRA\"]}")
			.andExpect(jsonPath("$.error.code").value(-32602));
	}

	@Test
	void updatePostKeepsTheIntegrations() throws Exception {
		this.client.call("create_post", "{\"title\": \"Arch\", \"slug\": \"mcp-kept\", \"content\": \"c\", \"integrations\": [\"ARCHITECTURE\"]}");
		this.client.call("update_post", "{\"slug\": \"mcp-kept\", \"baseVersion\": 0, \"content\": \"changed\"}")
			.andExpect(jsonPath("$.result.isError").value(false));
		this.client.call("read_post", "{\"slug\": \"mcp-kept\"}")
			.andExpect(jsonPath("$.result.structuredContent.integrations[0]").value("ARCHITECTURE"));
	}

}
