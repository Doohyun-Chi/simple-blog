package com.simpleblog.service;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import com.simpleblog.dto.PostProcessed;
import com.simpleblog.dto.PostSaved;
import com.simpleblog.repository.PostRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * The migration of the posts saved before the post processing and the history: when {@code ENFORCE_POST_MIGRATION} is true, every post,
 * page and template is queued once the application is ready, those already processed too, so a changed rule or a new processor
 * (the backup of the history, BackupProcessor) reaches them all. Left on, it
 * does so at each start. It queues the same event as a save, so the processing does not know the difference. When the last queued post
 * has been processed it logs that the migration is done, with the number of posts that failed.
 */
@Service
public class PostBackfill {

	private static final Logger log = LoggerFactory.getLogger(PostBackfill.class);

	private final PostRepository postRepository;

	private final ApplicationEventPublisher events;

	private final boolean enforced;

	/** The queued posts not processed yet, filled before the first is queued so that a fast one cannot empty it early. */
	private final Set<Long> pending = ConcurrentHashMap.newKeySet();

	private final AtomicInteger failures = new AtomicInteger();

	private volatile int total;

	public PostBackfill(PostRepository postRepository, ApplicationEventPublisher events,
			@Value("${ENFORCE_POST_MIGRATION:false}") boolean enforced) {
		this.postRepository = postRepository;
		this.events = events;
		this.enforced = enforced;
	}

	@EventListener(ApplicationReadyEvent.class)
	public void queueAllWhenEnforced() {
		if (!this.enforced) {
			return;
		}
		List<Long> ids = this.postRepository.listOfAllIds();
		this.total = ids.size();
		this.pending.addAll(ids);
		log.info("ENFORCE_POST_MIGRATION is true: {} posts, pages and templates are queued for processing; turn it off once they are done", ids.size());
		ids.forEach((id) -> this.events.publishEvent(new PostSaved(id)));
		if (ids.isEmpty()) {
			log.info("The post migration is done: there is no post, page or template");
		}
	}

	/** Counts a processed post off the migration, and logs once the last one is processed. A post that is no part of it changes nothing. */
	@EventListener
	public void countDone(PostProcessed event) {
		if (event.failed() && this.pending.contains(event.postId())) {
			this.failures.incrementAndGet();
		}
		if (this.pending.remove(event.postId()) && this.pending.isEmpty()) {
			log.info("The post migration is done: {} posts, pages and templates processed, {} failed; see the warnings above for those", this.total,
					this.failures.get());
		}
	}

}
