package com.simpleblog.component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import com.simpleblog.entity.HashTag;
import com.simpleblog.repository.HashTagRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Finds the tag of a key or makes it. It runs in a transaction of its own, so a tag made stays made whatever becomes of the caller's
 * transaction and a concurrent caller sees it. When two callers make the same new tag at once the unique key refuses the second, and
 * that one reads the tag the first made: the retry is a new transaction, whose reads see the commit of the other one.
 */
@Component
public class HashTagCreator {

	private final HashTagRepository tagRepository;

	private final TransactionTemplate transaction;

	private final Clock clock;

	public HashTagCreator(HashTagRepository tagRepository, PlatformTransactionManager transactionManager, Clock clock) {
		this.tagRepository = tagRepository;
		this.transaction = new TransactionTemplate(transactionManager);
		this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		this.clock = clock;
	}

	/** The id of the tag with this key; the tag is made with this word when there is none. */
	public long idOf(String key, String word) {
		try {
			return this.transaction.execute((status) -> findOrCreate(key, word));
		}
		catch (DataIntegrityViolationException ex) {
			return this.transaction.execute((status) -> this.tagRepository.findByTagKey(key).orElseThrow().id());
		}
	}

	private long findOrCreate(String key, String word) {
		return this.tagRepository.findByTagKey(key)
			.orElseGet(() -> this.tagRepository.saveAndFlush(HashTag.of(word, key, LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS))))
			.id();
	}

}
