package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import com.simpleblog.service.McpPostTools;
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
	private ObjectMapper mapper;

	@Test
	void everyListedToolCanBeCalledAndEveryCallableToolIsListed() throws IOException {
		assertThat(this.postTools.toolNames()).containsExactlyInAnyOrderElementsOf(listedNames());
	}

	private List<String> listedNames() throws IOException {
		try (InputStream in = new ClassPathResource("mcp/tools.json").getInputStream()) {
			JsonNode tools = this.mapper.readTree(in);
			return tools.valueStream().map((tool) -> tool.get("name").asString()).toList();
		}
	}

}
