package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import java.time.Instant;

import com.simpleblog.component.InMemorySocialQueue;
import com.simpleblog.dto.SocialRequest;
import com.simpleblog.entity.SocialAction;
import com.simpleblog.service.PostSocialService;
import com.simpleblog.service.SocialConsumer;
import org.junit.jupiter.api.Test;

/** A request that keeps failing stays on the queue for four attempts and is given up and deleted on the fifth. */
class SocialConsumerTests {

	@Test
	void leavesAFailingRequestOnTheQueueUntilTheFifthAttempt() {
		InMemorySocialQueue queue = new InMemorySocialQueue(10);
		PostSocialService service = mock(PostSocialService.class);
		doThrow(new IllegalStateException("database down")).when(service).apply(any());
		SocialConsumer consumer = new SocialConsumer(queue, service, false);
		queue.send(new SocialRequest(1, 2, "k", SocialAction.LIKE, Instant.parse("2026-11-29T00:00:00Z")));
		for (int attempt = 1; attempt <= 5; attempt++) {
			assertThat(consumer.consumeOnce()).as("attempt %d", attempt).isOne();
		}
		assertThat(consumer.consumeOnce()).isZero();
	}

}
