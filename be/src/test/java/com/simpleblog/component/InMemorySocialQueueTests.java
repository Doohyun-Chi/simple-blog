package com.simpleblog.component;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;

import com.simpleblog.dto.QueuedSocialRequest;
import com.simpleblog.dto.SocialRequest;
import com.simpleblog.entity.SocialAction;
import org.junit.jupiter.api.Test;

/** The like queue in memory: batches of ten, and a request taken but not deleted handed out again with a higher count. */
class InMemorySocialQueueTests {

	private final InMemorySocialQueue queue = new InMemorySocialQueue(10);

	private static SocialRequest request(int number) {
		return new SocialRequest(number, 1, "key-" + number, SocialAction.LIKE, Instant.parse("2026-11-29T00:00:00Z"));
	}

	@Test
	void handsOutAtMostTenAtATimeAndNothingWhenEmpty() {
		for (int number = 0; number < 12; number++) {
			this.queue.send(request(number));
		}
		List<QueuedSocialRequest> first = this.queue.receive();
		this.queue.delete(first);
		assertThat(first).hasSize(10).allSatisfy((taken) -> assertThat(taken.receiveCount()).isEqualTo(1));
		this.queue.delete(this.queue.receive());
		assertThat(this.queue.receive()).isEmpty();
	}

	@Test
	void handsOutARequestAgainUntilItIsDeleted() {
		this.queue.send(request(1));
		assertThat(this.queue.receive()).extracting(QueuedSocialRequest::receiveCount).containsExactly(1);
		List<QueuedSocialRequest> again = this.queue.receive();
		assertThat(again).extracting(QueuedSocialRequest::receiveCount).containsExactly(2);
		assertThat(again.getFirst().request()).isEqualTo(request(1));
		this.queue.delete(again);
		assertThat(this.queue.receive()).isEmpty();
	}

}
