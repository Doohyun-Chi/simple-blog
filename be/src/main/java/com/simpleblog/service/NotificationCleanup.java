package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import com.simpleblog.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Removes the read alerts older than a month, once a day (architecture-for-notification, Data Model). Unread ones stay. */
@Component
public class NotificationCleanup {

	private static final Logger log = LoggerFactory.getLogger(NotificationCleanup.class);

	private final NotificationRepository repository;

	private final Clock clock;

	private final TransactionTemplate transaction;

	public NotificationCleanup(NotificationRepository repository, Clock clock, PlatformTransactionManager transactions) {
		this.repository = repository;
		this.clock = clock;
		this.transaction = new TransactionTemplate(transactions);
	}

	@Scheduled(cron = "0 30 3 * * *")
	public void removeOldRead() {
		LocalDateTime before = LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS).minusMonths(1);
		int removed = this.transaction.execute((status) -> this.repository.deleteReadBefore(before));
		log.info("Removed {} read notifications older than one month", removed);
	}

}
