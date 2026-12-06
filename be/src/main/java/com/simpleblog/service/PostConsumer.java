package com.simpleblog.service;

import com.simpleblog.component.CacheRefresh;
import com.simpleblog.component.PostExcerpt;
import com.simpleblog.config.AsyncConfig;
import com.simpleblog.dto.PostContent;
import com.simpleblog.dto.PostProcessed;
import com.simpleblog.dto.PostSaved;
import com.simpleblog.repository.PostRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Processes a saved post off the request thread: the thumbnail and the summary are computed from its content once and kept in
 * TB_POST, so the lists and the share preview no longer read the content. The event is taken after the save commits, so the
 * content read here is the saved one, and a save that rolled back is never processed. Without a transaction, such as the
 * migration (PostBackfill), it is taken at once. A failure is logged and not retried: the next save or the migration redoes it.
 * Each post taken off the queue is announced as {@link PostProcessed}, whatever came of it.
 */
@Service
public class PostConsumer {

	private static final Logger log = LoggerFactory.getLogger(PostConsumer.class);

	private final PostRepository postRepository;

	private final PostExcerpt excerpt;

	private final CacheRefresh cacheRefresh;

	private final ApplicationEventPublisher events;

	public PostConsumer(PostRepository postRepository, PostExcerpt excerpt, CacheRefresh cacheRefresh,
			ApplicationEventPublisher events) {
		this.postRepository = postRepository;
		this.excerpt = excerpt;
		this.cacheRefresh = cacheRefresh;
		this.events = events;
	}

	@Async(AsyncConfig.POST_PROCESSING_EXECUTOR)
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
	public void process(PostSaved event) {
		boolean failed = false;
		try {
			this.postRepository.contentOf(event.postId()).ifPresent((post) -> keepProcessed(event.postId(), post));
		}
		catch (RuntimeException ex) {
			failed = true;
			log.warn("Post {} was not processed; the next save or the migration does it", event.postId(), ex);
		}
		this.events.publishEvent(new PostProcessed(event.postId(), failed));
	}

	/**
	 * Writes the result for the version that was read. A newer save in between leaves no row to update: it queued its own event,
	 * so this result is dropped.
	 */
	private void keepProcessed(Long id, PostContent post) {
		String thumbnail = this.excerpt.firstImageSourceOf(post.content()).orElse(null);
		String summary = this.excerpt.descriptionOf(post.content());
		if (this.postRepository.updateProcessed(id, post.version(), thumbnail, summary) == 1) {
			this.cacheRefresh.afterPostProcessed();
		}
	}

}
