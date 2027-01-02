package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.simpleblog.entity.AuthorKind;
import com.simpleblog.entity.NotificationInbox;
import com.simpleblog.entity.NotificationTitle;
import com.simpleblog.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Merges the waiting body change alerts every five minutes (architecture-for-notification, #2 and #3). Waiting changes of one user, post
 * and actor become one alert. If the user has an unread, shown one of the same kind, it is updated instead, and only while it is still
 * unread: a row read at that moment is not changed, and the waiting change is shown as a new alert.
 */
@Component
public class NotificationMerger {

	private static final Logger log = LoggerFactory.getLogger(NotificationMerger.class);

	private static final String BODY_CHANGE = NotificationTitle.POST_BODY_CHANGED.text();

	private final NotificationRepository repository;

	private final Clock clock;

	private final TransactionTemplate transaction;

	public NotificationMerger(NotificationRepository repository, Clock clock, PlatformTransactionManager transactions) {
		this.repository = repository;
		this.clock = clock;
		this.transaction = new TransactionTemplate(transactions);
	}

	@Scheduled(fixedDelay = 300_000)
	public void merge() {
		Map<MergeKey, List<Long>> groups = new LinkedHashMap<>();
		for (NotificationInbox waiting : this.repository.listOfWaiting()) {
			groups.computeIfAbsent(MergeKey.of(waiting), (key) -> new ArrayList<>()).add(waiting.id());
		}
		groups.values().forEach(this::mergeSafely);
	}

	/** A failing group is logged without its content; the groups after it still merge, and it is tried again next time. */
	private void mergeSafely(List<Long> ids) {
		try {
			this.transaction.executeWithoutResult((status) -> mergeGroup(ids));
		}
		catch (RuntimeException failure) {
			log.warn("A group of {} waiting notifications was not merged ({})", ids.size(), failure.getClass().getSimpleName());
		}
	}

	/** One group is one transaction: its alerts are loaded again inside it, so that the changes are written; either all or none. */
	void mergeGroup(List<Long> ids) {
		List<NotificationInbox> group = this.repository.listOfIds(ids);
		if (group.isEmpty()) {
			return;
		}
		NotificationInbox latest = group.stream()
			.max(Comparator.comparing(NotificationInbox::createdDatetime).thenComparing(NotificationInbox::id))
			.orElseThrow();
		MergeKey key = MergeKey.of(latest);
		boolean updated = updateUnread(key, latest);
		for (NotificationInbox waiting : group) {
			if (waiting != latest || updated) {
				this.repository.delete(waiting);
			}
		}
		if (!updated) {
			latest.publish(siteNow());
		}
	}

	/** Updates the unread alert of the same kind with the latest change; false when there is none or it was read meanwhile. */
	private boolean updateUnread(MergeKey key, NotificationInbox latest) {
		List<NotificationInbox> existing = this.repository.unreadOfBodyChange(key.userId(), key.postId(), key.actorId(), key.kind(),
				BODY_CHANGE);
		if (existing.isEmpty()) {
			return false;
		}
		return this.repository.refreshIfUnread(existing.get(0).id(), latest.createdDatetime(), latest.message()) == 1;
	}

	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

	/** The waiting alerts that merge together: the user, the post and the actor. */
	private record MergeKey(Long userId, Long postId, Long actorId, AuthorKind kind) {

		static MergeKey of(NotificationInbox alert) {
			return new MergeKey(alert.userId(), alert.postId(), alert.actorId(), alert.actorKind());
		}

	}

}
