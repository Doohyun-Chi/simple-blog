package com.simpleblog.component;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageBatchRequestEntry;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.MessageSystemAttributeName;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import com.simpleblog.dto.QueuedSocialRequest;
import com.simpleblog.dto.SocialRequest;

/**
 * The like queue on an SQS standard queue, as the blog post architecture-for-social-features plans it: long polling
 * (20 seconds) and batches of up to ten for receiving and deleting, and a small JSON body. A body that is not a request is
 * logged and deleted, as no consumer can ever apply it.
 */
public class SqsSocialQueue implements SocialQueue, AutoCloseable {

	private static final Logger log = LoggerFactory.getLogger(SqsSocialQueue.class);

	private static final int WAIT_SECONDS = 20;

	private static final int BATCH = 10;

	private final SqsClient sqs;

	private final String queueUrl;

	private final JsonMapper json;

	public SqsSocialQueue(SqsClient sqs, String queueUrl, JsonMapper json) {
		this.sqs = sqs;
		this.queueUrl = queueUrl;
		this.json = json;
	}

	@Override
	public void send(SocialRequest request) {
		this.sqs.sendMessage((send) -> send.queueUrl(this.queueUrl).messageBody(this.json.writeValueAsString(request)));
	}

	@Override
	public List<QueuedSocialRequest> receive() {
		List<Message> messages = this.sqs.receiveMessage((receive) -> receive.queueUrl(this.queueUrl)
			.waitTimeSeconds(WAIT_SECONDS)
			.maxNumberOfMessages(BATCH)
			.messageSystemAttributeNames(MessageSystemAttributeName.APPROXIMATE_RECEIVE_COUNT)).messages();
		return messages.stream().map(this::requestOf).flatMap(Optional::stream).toList();
	}

	@Override
	public void delete(List<QueuedSocialRequest> requests) {
		if (requests.isEmpty()) {
			return;
		}
		List<DeleteMessageBatchRequestEntry> entries = IntStream.range(0, requests.size())
			.mapToObj((index) -> DeleteMessageBatchRequestEntry.builder()
				.id(Integer.toString(index))
				.receiptHandle(requests.get(index).handle())
				.build())
			.toList();
		this.sqs.deleteMessageBatch((delete) -> delete.queueUrl(this.queueUrl).entries(entries))
			.failed()
			.forEach((failed) -> log.warn("Could not delete a like request from the queue: {} {}", failed.code(), failed.message()));
	}

	/** Closes the SQS client when the server stops. */
	@Override
	public void close() {
		this.sqs.close();
	}

	private Optional<QueuedSocialRequest> requestOf(Message message) {
		try {
			SocialRequest request = this.json.readValue(message.body(), SocialRequest.class);
			return Optional.of(new QueuedSocialRequest(request, message.receiptHandle(), receiveCountOf(message)));
		}
		catch (JacksonException ex) {
			log.error("Dropped a message that is not a like request: {}", message.body(), ex);
			this.sqs.deleteMessage((delete) -> delete.queueUrl(this.queueUrl).receiptHandle(message.receiptHandle()));
			return Optional.empty();
		}
	}

	private static int receiveCountOf(Message message) {
		String count = message.attributes().get(MessageSystemAttributeName.APPROXIMATE_RECEIVE_COUNT);
		return count == null ? 1 : Integer.parseInt(count);
	}

}
