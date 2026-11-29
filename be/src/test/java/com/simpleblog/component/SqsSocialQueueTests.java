package com.simpleblog.component;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.simpleblog.dto.QueuedSocialRequest;
import com.simpleblog.dto.SocialRequest;
import com.simpleblog.entity.SocialAction;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageBatchRequest;
import software.amazon.awssdk.services.sqs.model.DeleteMessageBatchResponse;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.DeleteMessageResponse;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.MessageSystemAttributeName;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageResponse;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageResponse;
import tools.jackson.databind.json.JsonMapper;

/** The like queue on SQS, against a fake client: the JSON body, long polling in batches, the receive count and bad bodies. */
class SqsSocialQueueTests {

	private static final String URL = "https://sqs.example/queue";

	private static final SocialRequest REQUEST = new SocialRequest(7, 3, "key-1", SocialAction.UNLIKE,
			Instant.parse("2026-11-29T01:02:03.456Z"));

	/** Answers receives with the messages given, and keeps what was sent and deleted. */
	private static final class FakeSqs implements SqsClient {

		final List<String> sent = new ArrayList<>();

		final List<String> deleted = new ArrayList<>();

		final List<ReceiveMessageRequest> receives = new ArrayList<>();

		List<Message> toReceive = List.of();

		@Override
		public SendMessageResponse sendMessage(SendMessageRequest request) {
			this.sent.add(request.messageBody());
			return SendMessageResponse.builder().build();
		}

		@Override
		public ReceiveMessageResponse receiveMessage(ReceiveMessageRequest request) {
			this.receives.add(request);
			return ReceiveMessageResponse.builder().messages(this.toReceive).build();
		}

		@Override
		public DeleteMessageBatchResponse deleteMessageBatch(DeleteMessageBatchRequest request) {
			request.entries().forEach((entry) -> this.deleted.add(entry.receiptHandle()));
			return DeleteMessageBatchResponse.builder().build();
		}

		@Override
		public DeleteMessageResponse deleteMessage(DeleteMessageRequest request) {
			this.deleted.add(request.receiptHandle());
			return DeleteMessageResponse.builder().build();
		}

		@Override
		public String serviceName() {
			return "sqs";
		}

		@Override
		public void close() {
		}

	}

	private final FakeSqs sqs = new FakeSqs();

	private final SqsSocialQueue queue = new SqsSocialQueue(this.sqs, URL, JsonMapper.builder().build());

	private static Message message(String handle, String body, String receiveCount) {
		return Message.builder()
			.receiptHandle(handle)
			.body(body)
			.attributes(Map.of(MessageSystemAttributeName.APPROXIMATE_RECEIVE_COUNT, receiveCount))
			.build();
	}

	@Test
	void sendsARequestThatComesBackTheSameWithItsReceiveCount() {
		this.queue.send(REQUEST);
		assertThat(this.sqs.sent.getFirst()).contains("\"action\":\"unlike\"", "\"issuedKey\":\"key-1\"");
		this.sqs.toReceive = List.of(message("h1", this.sqs.sent.getFirst(), "3"));
		assertThat(this.queue.receive()).containsExactly(new QueuedSocialRequest(REQUEST, "h1", 3));
		ReceiveMessageRequest receive = this.sqs.receives.getFirst();
		assertThat(receive.queueUrl()).isEqualTo(URL);
		assertThat(receive.waitTimeSeconds()).isEqualTo(20);
		assertThat(receive.maxNumberOfMessages()).isEqualTo(10);
	}

	@Test
	void dropsABodyThatIsNotARequestAndDeletesInBatches() {
		this.queue.send(REQUEST);
		this.sqs.toReceive = List.of(message("bad", "not json", "1"), message("good", this.sqs.sent.getFirst(), "1"));
		List<QueuedSocialRequest> received = this.queue.receive();
		assertThat(received).extracting(QueuedSocialRequest::handle).containsExactly("good");
		this.queue.delete(received);
		this.queue.delete(List.of());
		assertThat(this.sqs.deleted).containsExactly("bad", "good");
	}

}
