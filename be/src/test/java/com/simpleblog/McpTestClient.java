package com.simpleblog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** The JSON-RPC messages that the MockMvc tests send to the MCP server (POST /mcp/v1), with the key of their user. */
final class McpTestClient {

	static final String MCP = "/mcp/v1";

	private final MockMvc mockMvc;

	private final String key;

	McpTestClient(MockMvc mockMvc, String key) {
		this.mockMvc = mockMvc;
		this.key = key;
	}

	/** Sends the message with this key, or none when the key is null. */
	ResultActions rpc(String key, String body) throws Exception {
		var request = post(MCP).contentType(MediaType.APPLICATION_JSON).content(body);
		return this.mockMvc.perform(key == null ? request : request.header(HttpHeaders.AUTHORIZATION, "Bearer " + key));
	}

	/** Calls the tool with its arguments, with the key of this client. */
	ResultActions call(String tool, String arguments) throws Exception {
		return rpc(this.key, """
				{"jsonrpc": "2.0", "id": 1, "method": "tools/call", "params": {"name": "%s", "arguments": %s}}""".formatted(tool, arguments));
	}

}
