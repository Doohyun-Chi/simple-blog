package com.simpleblog.service;

import java.io.UncheckedIOException;

import com.simpleblog.component.PostHistoryStore;
import com.simpleblog.dto.PostDeleted;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Removes the history of a deleted post once the deletion commits, so a deletion that rolls back keeps it. The row is gone by
 * then, so a history that cannot be removed is only logged: it is left behind, unreachable, rather than failing a deletion that
 * has already happened.
 */
@Service
public class HistoryCleanup {

	private static final Logger log = LoggerFactory.getLogger(HistoryCleanup.class);

	private final PostHistoryStore historyStore;

	public HistoryCleanup(PostHistoryStore historyStore) {
		this.historyStore = historyStore;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void removeHistory(PostDeleted event) {
		try {
			this.historyStore.removeAll(event.postId());
		}
		catch (UncheckedIOException ex) {
			log.warn("Left the history of the deleted post {} behind", event.postId(), ex);
		}
	}

}
