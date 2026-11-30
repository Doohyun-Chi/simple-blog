package com.simpleblog.component;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class SlackWebhookTests {

	private final List<String> bodies = new ArrayList<>();

	private HttpServer server;

	private int status = 200;

	@BeforeEach
	void start() throws IOException {
		this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		this.server.createContext("/hook", exchange -> {
			this.bodies.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			exchange.sendResponseHeaders(this.status, -1);
			exchange.close();
		});
		this.server.start();
	}

	@AfterEach
	void stop() {
		this.server.stop(0);
	}

	private SlackWebhook webhook(String url) {
		return new SlackWebhook(url, JsonMapper.builder().build());
	}

	private String hookUrl() {
		return "http://127.0.0.1:%d/hook".formatted(this.server.getAddress().getPort());
	}

	@Test
	void postsTheTextAsJson() {
		webhook(hookUrl()).post("New \"user\"\nhere");
		assertThat(this.bodies).containsExactly("{\"text\":\"New \\\"user\\\"\\nhere\"}");
	}

	@Test
	void sendsNothingWithoutAUrl() {
		webhook("").post("ignored");
		assertThat(this.bodies).isEmpty();
	}

	@Test
	void aRefusedMessageIsOnlyLogged() {
		this.status = 404;
		webhook(hookUrl()).post("lost");
		assertThat(this.bodies).hasSize(1);
	}

	@Test
	void anUnreachableWebhookIsOnlyLogged() {
		String url = hookUrl();
		this.server.stop(0);
		webhook(url).post("lost");
		assertThat(this.bodies).isEmpty();
	}

}
