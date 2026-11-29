package com.simpleblog.service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Service;

import com.simpleblog.component.SocialQueue;
import com.simpleblog.dto.QueuedSocialRequest;

/**
 * The one consumer of the like queue: a thread that takes requests and applies them one at a time, so the count of a post is
 * never changed by two at once. There is no dead-letter queue: a request that fails is logged and left on the queue to be
 * tried again, and after {@value #MAX_ATTEMPTS} attempts it is logged as given up and deleted. The log lines hold the whole
 * request, so it can be applied again by hand. {@code simpleblog.social.consumer.enabled=false} keeps the thread from
 * starting, for tests that call {@link #consumeOnce()} themselves.
 */
@Service
public class SocialConsumer implements SmartLifecycle {

	private static final Logger log = LoggerFactory.getLogger(SocialConsumer.class);

	static final int MAX_ATTEMPTS = 5;

	private static final long PAUSE_AFTER_QUEUE_FAILURE_MILLIS = 5000;

	private final SocialQueue queue;

	private final PostSocialService socialService;

	private final boolean enabled;

	private volatile Thread worker;

	public SocialConsumer(SocialQueue queue, PostSocialService socialService,
			@Value("${simpleblog.social.consumer.enabled:true}") boolean enabled) {
		this.queue = queue;
		this.socialService = socialService;
		this.enabled = enabled;
	}

	/** Takes one batch from the queue and applies it, deleting what is done or given up; answers how many were taken. */
	public int consumeOnce() {
		long start = System.nanoTime();
		List<QueuedSocialRequest> taken = this.queue.receive();
		log.info("[like-debug] received {} from queue in {} ms", taken.size(), millisSince(start));
		List<QueuedSocialRequest> done = new ArrayList<>();
		for (QueuedSocialRequest request : taken) {
			if (applied(request)) {
				done.add(request);
			}
		}
		long deleting = System.nanoTime();
		this.queue.delete(done);
		log.info("[like-debug] deleted {} from queue in {} ms", done.size(), millisSince(deleting));
		return taken.size();
	}

	private static long millisSince(long nanoStart) {
		return (System.nanoTime() - nanoStart) / 1_000_000;
	}

	/** Whether the request is done with: applied, or failed too often to be tried again. */
	private boolean applied(QueuedSocialRequest queued) {
		log.info("[like-debug] received from queue key={} attempt={} {} ms after the request", queued.request().issuedKey(),
				queued.receiveCount(), Duration.between(queued.request().requestedAt(), Instant.now()).toMillis());
		try {
			long start = System.nanoTime();
			this.socialService.apply(queued.request());
			log.info("[like-debug] applied key={} in {} ms", queued.request().issuedKey(), millisSince(start));
			return true;
		}
		catch (RuntimeException ex) {
			if (queued.receiveCount() >= MAX_ATTEMPTS) {
				log.error("Gave up a like request after {} attempts, deleted from the queue: {}", queued.receiveCount(), queued.request(), ex);
				return true;
			}
			log.warn("Failed to apply a like request (attempt {}), left on the queue: {}", queued.receiveCount(), queued.request(), ex);
			return false;
		}
	}

	private void run() {
		while (!Thread.currentThread().isInterrupted()) {
			try {
				consumeOnce();
			}
			catch (RuntimeException ex) {
				log.warn("Could not take like requests from the queue; trying again shortly", ex);
				pause();
			}
		}
	}

	private void pause() {
		try {
			Thread.sleep(PAUSE_AFTER_QUEUE_FAILURE_MILLIS);
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
		}
	}

	@Override
	public void start() {
		if (this.enabled) {
			this.worker = Thread.ofPlatform().name("social-consumer").daemon().start(this::run);
		}
	}

	@Override
	public void stop() {
		Thread running = this.worker;
		this.worker = null;
		if (running != null) {
			running.interrupt();
		}
	}

	@Override
	public boolean isRunning() {
		return this.worker != null;
	}

}
