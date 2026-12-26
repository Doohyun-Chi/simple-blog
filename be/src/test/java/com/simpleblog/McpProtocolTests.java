package com.simpleblog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.InputStream;

import com.simpleblog.entity.BlogUser;
import com.simpleblog.service.UserService;
import com.simpleblog.service.UserSettingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/** POST /mcp/v1 of be/mcpapispec.yaml against H2: the key, the origin, the protocol and the JSON-RPC errors. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class McpProtocolTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserService userService;

	@Autowired
	private UserSettingService settingService;

	@Autowired
	private ObjectMapper mapper;

	private McpTestClient client;

	private BlogUser owner;

	private String key;

	@BeforeEach
	void issueKey() {
		this.owner = this.userService.registration("owner@example.com", "google");
		this.key = this.settingService.renewAccessKey(this.owner.id()).mcpAccessKey();
		this.client = new McpTestClient(this.mockMvc, this.key);
	}

	@Test
	void refusesACallWithoutACurrentKey() throws Exception {
		String ping = "{\"jsonrpc\": \"2.0\", \"id\": 1, \"method\": \"ping\"}";
		client.rpc(null, ping).andExpect(status().isUnauthorized()).andExpect(header().string("WWW-Authenticate", "Bearer"));
		client.rpc("not-a-key", ping).andExpect(status().isUnauthorized());
		this.mockMvc.perform(post(McpTestClient.MCP).contentType(MediaType.APPLICATION_JSON).content(ping).header(HttpHeaders.AUTHORIZATION, "Basic abc"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void stopsWorkingWhenTheKeyIsRenewed() throws Exception {
		String ping = "{\"jsonrpc\": \"2.0\", \"id\": 1, \"method\": \"ping\"}";
		client.rpc(this.key, ping).andExpect(status().isOk());
		this.settingService.renewAccessKey(this.owner.id());
		client.rpc(this.key, ping).andExpect(status().isUnauthorized());
	}

	@Test
	void refusesAnOriginThatIsNotAllowed() throws Exception {
		this.mockMvc.perform(post(McpTestClient.MCP).contentType(MediaType.APPLICATION_JSON).header(HttpHeaders.ORIGIN, "http://evil.example")
			.header(HttpHeaders.AUTHORIZATION, "Bearer " + this.key).content("{\"jsonrpc\": \"2.0\", \"id\": 1, \"method\": \"ping\"}"))
			.andExpect(status().isForbidden());
	}

	@Test
	void answersTheHandshakePingAndTheListOfTools() throws Exception {
		client.rpc(this.key, "{\"jsonrpc\": \"2.0\", \"id\": \"a\", \"method\": \"initialize\", \"params\": {\"protocolVersion\": \"1999-01-01\"}}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value("a"))
			.andExpect(jsonPath("$.result.protocolVersion").value("2025-06-18"))
			.andExpect(jsonPath("$.result.capabilities.tools.listChanged").value(false))
			.andExpect(jsonPath("$.result.serverInfo.name").value("simple-blog"));
		client.rpc(this.key, "{\"jsonrpc\": \"2.0\", \"id\": 2, \"method\": \"ping\"}").andExpect(status().isOk())
			.andExpect(jsonPath("$.result").isEmpty());
		client.rpc(this.key, "{\"jsonrpc\": \"2.0\", \"id\": 3, \"method\": \"tools/list\"}").andExpect(status().isOk())
			.andExpect(jsonPath("$.result.tools.length()").value(listedToolCount()))
			.andExpect(jsonPath("$.result.tools[?(@.name == 'list_posts')]").exists())
			.andExpect(jsonPath("$.result.tools[?(@.name == 'read_media_source')].annotations.readOnlyHint").value(true))
			.andExpect(jsonPath("$.result.tools[?(@.name == 'update_post')]").exists())
			.andExpect(jsonPath("$.result.tools[?(@.name == 'list_templates')].annotations.readOnlyHint").value(true))
			.andExpect(jsonPath("$.result.tools[?(@.name == 'read_post_section_structure')].annotations.readOnlyHint").value(true))
			.andExpect(jsonPath("$.result.tools[?(@.name == 'update_post_section')].annotations.readOnlyHint").value(false))
			.andExpect(jsonPath("$.result.tools[?(@.name == 'read_post_changes')].annotations.readOnlyHint").value(true))
			.andExpect(jsonPath("$.result.tools[?(@.name == 'read_post_decisions')].annotations.readOnlyHint").value(true));
	}

	private int listedToolCount() throws IOException {
		try (InputStream in = new ClassPathResource("mcp/tools.json").getInputStream()) {
			return this.mapper.readTree(in).size();
		}
	}

	@Test
	void acceptsANotificationWithoutAnAnswer() throws Exception {
		client.rpc(this.key, "{\"jsonrpc\": \"2.0\", \"method\": \"notifications/initialized\"}").andExpect(status().isAccepted());
	}

	@Test
	void answersJsonRpcErrorsForWhatItCannotRead() throws Exception {
		client.rpc(this.key, "{\"jsonrpc\": \"2.0\", \"id\": 5, \"method\": \"nope\"}").andExpect(status().isOk())
			.andExpect(jsonPath("$.error.code").value(-32601));
		client.rpc(this.key, "[{\"jsonrpc\": \"2.0\", \"id\": 1, \"method\": \"ping\"}]").andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.error.code").value(-32600));
		client.rpc(this.key, "{\"jsonrpc\": \"1.0\", \"id\": 1, \"method\": \"ping\"}").andExpect(status().isBadRequest());
		client.rpc(this.key, "{oops").andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value(-32700))
			.andExpect(jsonPath("$.id").isEmpty());
	}

	@Test
	void refusesAGetAndABodyThatIsNotJson() throws Exception {
		this.mockMvc.perform(get(McpTestClient.MCP).header(HttpHeaders.AUTHORIZATION, "Bearer " + this.key)).andExpect(status().isMethodNotAllowed());
		this.mockMvc.perform(post(McpTestClient.MCP).contentType(MediaType.TEXT_PLAIN).content("x").header(HttpHeaders.AUTHORIZATION, "Bearer " + this.key))
			.andExpect(status().isUnsupportedMediaType());
	}

	@Test
	void refusesCallsThatAreNotShapedRight() throws Exception {
		client.call("no_such_tool", "{}").andExpect(jsonPath("$.error.code").value(-32602));
		client.call("read_post", "{}").andExpect(jsonPath("$.error.code").value(-32602));
		client.call("read_post", "{\"slug\": 5}").andExpect(jsonPath("$.error.code").value(-32602));
		client.call("list_posts", "{\"limit\": 0}").andExpect(jsonPath("$.error.code").value(-32602));
		client.call("list_posts", "{\"limit\": 51}").andExpect(jsonPath("$.error.code").value(-32602));
		client.call("list_posts", "{\"limit\": \"5\"}").andExpect(jsonPath("$.error.code").value(-32602));
		client.call("list_posts", "[]").andExpect(jsonPath("$.error.code").value(-32602));
		client.rpc(this.key, "{\"jsonrpc\": \"2.0\", \"id\": 1, \"method\": \"tools/call\", \"params\": {}}")
			.andExpect(jsonPath("$.error.code").value(-32602));
	}

}
