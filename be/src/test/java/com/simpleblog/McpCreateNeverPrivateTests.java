package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import com.simpleblog.entity.BlogUser;
import com.simpleblog.service.UserService;
import com.simpleblog.service.UserSettingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * An agent over MCP can never set a post private: the MCP tools send no status, so a created post is a draft whatever the arguments
 * say, and a circle post cannot be made by an agent at all (architecture-for-circle #140).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class McpCreateNeverPrivateTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserService userService;

	@Autowired
	private UserSettingService settingService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private McpTestClient client;

	@BeforeEach
	void issueKey() {
		BlogUser owner = this.userService.registration("agent-owner@example.com", "google");
		this.client = new McpTestClient(this.mockMvc, this.settingService.renewAccessKey(owner.id()).mcpAccessKey());
	}

	@Test
	void aCreatedPostIsADraftWhateverStatusTheAgentAsks() throws Exception {
		this.client.call("create_post", "{\"title\": \"Agent post\", \"slug\": \"agent-private\", \"content\": \"body\", \"status\": \"private\"}")
			.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
		assertThat(this.jdbcTemplate.queryForObject("select status from tb_post where SLUG = 'agent-private'", String.class)).isEqualTo("draft");
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_circle_post", Integer.class)).isZero();
	}

}
