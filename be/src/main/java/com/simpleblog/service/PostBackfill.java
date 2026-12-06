package com.simpleblog.service;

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
 * The migration of the posts saved before the post processing: when {@code ENFORCE_POST_MIGRATION} is true, every post and page is
 * queued once the application is ready, those already processed too, so a changed rule or a new processor reaches them all. Left on, it
 * does so at each start. It queues the same event as a save, so the processing does not know the difference.
 */
@Service
public class PostBackfill {

	private static final Logger log = LoggerFactory.getLogger(PostBackfill.class);

	private final PostRepository postRepository;

	private final ApplicationEventPublisher events;

	private final boolean enforced;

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
		this.postRepository.listOfProcessedIds().forEach((id) -> this.events.publishEvent(new PostSaved(id)));
		log.info("ENFORCE_POST_MIGRATION is true: every post and page is queued for processing; turn it off once they are done");
	}

}
