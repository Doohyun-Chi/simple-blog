package com.simpleblog.component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Posts a message to the Slack incoming webhook of {@code simpleblog.slack.signup-webhook-url}. Without a URL nothing is
 * sent. A message that cannot be delivered is only logged: Slack is never a reason for a request to fail.
 */
@Component
public class SlackWebhook {

	private static final Logger log = LoggerFactory.getLogger(SlackWebhook.class);

	private static final Duration TIMEOUT = Duration.ofSeconds(5);

	private final String webhookUrl;

	private final JsonMapper json;

	private final HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

	public SlackWebhook(@Value("${simpleblog.slack.signup-webhook-url:}") String webhookUrl, JsonMapper json) {
		this.webhookUrl = webhookUrl;
		this.json = json;
	}

	/** Sends the text to the channel of the webhook, when one is configured. */
	public void post(String text) {
		if (this.webhookUrl.isBlank()) {
			return;
		}
		HttpRequest request = HttpRequest.newBuilder(URI.create(this.webhookUrl)).timeout(TIMEOUT).header("Content-Type", "application/json")
			.POST(HttpRequest.BodyPublishers.ofString(this.json.writeValueAsString(Map.of("text", text)))).build();
		try {
			HttpResponse<String> response = this.client.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() != 200) {
				log.warn("Slack refused a message with {}: {}", response.statusCode(), response.body());
			}
		}
		catch (IOException ex) {
			log.warn("A message could not be sent to Slack", ex);
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
		}
	}

}
