package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import com.simpleblog.dto.ChangeActor;
import com.simpleblog.entity.NotificationInbox;
import com.simpleblog.entity.NotificationTitle;
import com.simpleblog.repository.NotificationRepository;
import org.springframework.stereotype.Component;

/** Saves the alerts the processors make: shown at once, or waiting to be merged (a body change). */
@Component
public class NotificationWriter {

	private final NotificationRepository repository;

	private final Clock clock;

	public NotificationWriter(NotificationRepository repository, Clock clock) {
		this.repository = repository;
		this.clock = clock;
	}

	/** An alert shown now. */
	public void publish(long userId, Long postId, ChangeActor actor, NotificationTitle title, String message) {
		LocalDateTime now = siteNow();
		this.repository.save(NotificationInbox.of(userId, postId, actor, title, message, now, now));
	}

	/** A body change waiting to be merged with the others of the same user, post and actor. */
	public void waitForMerge(long userId, long postId, ChangeActor actor, String message) {
		this.repository.save(NotificationInbox.of(userId, postId, actor, NotificationTitle.POST_BODY_CHANGED, message, siteNow(), null));
	}

	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
