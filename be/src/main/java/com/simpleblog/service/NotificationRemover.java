package com.simpleblog.service;

import com.simpleblog.dto.PostDeleted;
import com.simpleblog.repository.NotificationRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Removes the alerts of a post when the post is deleted (architecture-for-notification, #4 and #12). It runs in the transaction of the
 * delete, so the alerts go with the post or not at all; the index on the post keeps it from reading the whole table.
 */
@Component
public class NotificationRemover {

	private final NotificationRepository repository;

	public NotificationRemover(NotificationRepository repository) {
		this.repository = repository;
	}

	@EventListener
	@Transactional
	public void onPostDeleted(PostDeleted event) {
		this.repository.deleteOfPost(event.postId());
	}

}
