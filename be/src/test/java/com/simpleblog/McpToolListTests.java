package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.simpleblog.service.McpDecisionTools;
import com.simpleblog.service.McpPostTools;
import com.simpleblog.service.McpWorklogTools;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** The tools that tools/list shows (mcp/tools.json) are the tools that McpPostTools can call, and the other way round. */
@SpringBootTest
class McpToolListTests {

	@Autowired
	private McpPostTools postTools;

	@Autowired
	private McpDecisionTools decisionTools;

	@Autowired
	private McpWorklogTools worklogTools;

	@Autowired
	private ObjectMapper mapper;

	@Test
	void everyListedToolCanBeCalledAndEveryCallableToolIsListed() throws IOException {
		Set<String> callable = new HashSet<>(this.postTools.toolNames());
		callable.addAll(this.decisionTools.toolNames());
		callable.addAll(this.worklogTools.toolNames());
		assertThat(callable).containsExactlyInAnyOrderElementsOf(listedNames());
	}

	/** The schema of create_post lists the optional integrations argument as an array of the IntegrationType codes, not required. */
	@Test
	void createPostListsTheIntegrationsArgument() throws IOException {
		JsonNode argument = toolNamed("create_post").get("inputSchema").get("properties").get("integrations");
		assertThat(argument.get("type").asString()).isEqualTo("array");
		assertThat(argument.get("items").get("type").asString()).isEqualTo("string");
		assertThat(argument.get("items").get("enum").valueStream().map(JsonNode::asString).toList()).containsExactly("ARCHITECTURE");
		assertThat(toolNamed("create_post").get("inputSchema").get("required").valueStream().map(JsonNode::asString).toList())
			.doesNotContain("integrations");
	}

	private JsonNode toolNamed(String name) throws IOException {
		try (InputStream in = new ClassPathResource("mcp/tools.json").getInputStream()) {
			return this.mapper.readTree(in).valueStream().filter((tool) -> tool.get("name").asString().equals(name)).findFirst().orElseThrow();
		}
	}

	private List<String> listedNames() throws IOException {
		try (InputStream in = new ClassPathResource("mcp/tools.json").getInputStream()) {
			JsonNode tools = this.mapper.readTree(in);
			return tools.valueStream().map((tool) -> tool.get("name").asString()).toList();
		}
	}

}
