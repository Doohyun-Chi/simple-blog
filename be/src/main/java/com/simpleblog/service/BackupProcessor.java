package com.simpleblog.service;

import com.simpleblog.component.PostHistoryStore;
import com.simpleblog.config.AsyncConfig;
import com.simpleblog.dto.PostBackup;
import com.simpleblog.dto.PostSaved;
import com.simpleblog.repository.PostRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Keeps a backup of a saved post, page or template off the request thread, in the history of the post. Like the post processing
 * (PostConsumer) it takes the event after the save commits and reads the row as it is then, so it backs up the latest version, and
 * it runs on the executor of the post processing; it is a listener of its own so that neither a failed backup nor a failed
 * processing hinders the other. A version that has a backup already is left as it is, so the migration may run again. A failure
 * is logged and not retried, and a save that follows another before this ran leaves the backup of the first one out.
 */
@Service
public class BackupProcessor {

	private static final Logger log = LoggerFactory.getLogger(BackupProcessor.class);

	private final PostRepository postRepository;

	private final PostHistoryStore historyStore;

	public BackupProcessor(PostRepository postRepository, PostHistoryStore historyStore) {
		this.postRepository = postRepository;
		this.historyStore = historyStore;
	}

	@Async(AsyncConfig.POST_PROCESSING_EXECUTOR)
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
	public void backUp(PostSaved event) {
		try {
			this.postRepository.findById(event.postId())
				.map(PostBackup::from)
				.ifPresent((backup) -> this.historyStore.saveIfAbsent(event.postId(), backup));
		}
		catch (RuntimeException ex) {
			log.warn("Post {} was not backed up; the next save or the migration does it", event.postId(), ex);
		}
	}

}
