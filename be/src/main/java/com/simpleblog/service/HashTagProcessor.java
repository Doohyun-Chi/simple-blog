package com.simpleblog.service;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.simpleblog.component.HashTagTokens;
import com.simpleblog.component.HashTagWriter;
import com.simpleblog.component.PostHistoryStore;
import com.simpleblog.config.AsyncConfig;
import com.simpleblog.dto.PostDeleted;
import com.simpleblog.dto.PostHashTags;
import com.simpleblog.dto.PostHistoryVersion;
import com.simpleblog.dto.PostSaved;
import com.simpleblog.repository.PostRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Keeps TB_HASHTAG and TB_HASHTAG_REF in step with the hash tags of the posts, off the request thread, as a listener of its own like
 * the backup (BackupProcessor) and the post processing (PostConsumer), so that none of them hinders the others. After a save it takes
 * the tags of the row as it is then and compares them with those of the highest version in the history below it; it does not wait
 * for the backup of the version just saved. Without such a version the earlier tags are none. After a delete the history is gone, so
 * the rows of the post decide. A failure is logged and not retried; the rebuild of the tags ({@link HashTagService#rebuild}) mends it.
 */
@Service
public class HashTagProcessor {

	private static final Logger log = LoggerFactory.getLogger(HashTagProcessor.class);

	private final PostRepository postRepository;

	private final PostHistoryStore historyStore;

	private final HashTagTokens tokens;

	private final HashTagWriter writer;

	public HashTagProcessor(PostRepository postRepository, PostHistoryStore historyStore, HashTagTokens tokens, HashTagWriter writer) {
		this.postRepository = postRepository;
		this.historyStore = historyStore;
		this.tokens = tokens;
		this.writer = writer;
	}

	@Async(AsyncConfig.POST_PROCESSING_EXECUTOR)
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
	public void follow(PostSaved event) {
		try {
			this.postRepository.hashTagsOf(event.postId()).ifPresent(this::reflect);
		}
		catch (RuntimeException ex) {
			log.warn("The hash tags of post {} were not recorded; rebuild them with PUT /internal/api/v1/hashtags", event.postId(), ex);
		}
	}

	@Async(AsyncConfig.POST_PROCESSING_EXECUTOR)
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
	public void forget(PostDeleted event) {
		try {
			this.writer.detachAll(event.postId());
		}
		catch (RuntimeException ex) {
			log.warn("The hash tags of the deleted post {} were not removed; rebuild them with PUT /internal/api/v1/hashtags", event.postId(), ex);
		}
	}

	/** Adds the post to the tags it has now and had not, and takes it off those it had and has not. */
	private void reflect(PostHashTags current) {
		Map<String, String> now = this.tokens.tagsOf(current.hashTags());
		Set<String> before = this.tokens.tagsOf(earlierHashTags(current)).keySet();
		Map<String, String> added = now.entrySet()
			.stream()
			.filter((tag) -> !before.contains(tag.getKey()))
			.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
		Set<String> removed = before.stream().filter((key) -> !now.containsKey(key)).collect(Collectors.toSet());
		this.writer.change(current.id(), added, removed);
	}

	/** The hash tags of the highest saved version below the current one; empty when the history has none. */
	private String earlierHashTags(PostHashTags current) {
		return this.historyStore.listOfVersions(current.id())
			.stream()
			.filter((entry) -> entry.version() < current.version())
			.findFirst()
			.flatMap((entry) -> this.historyStore.read(current.id(), entry.version()))
			.map(PostHistoryVersion::hashTags)
			.orElse("");
	}

}
