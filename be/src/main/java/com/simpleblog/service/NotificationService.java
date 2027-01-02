package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.simpleblog.dto.NotificationCount;
import com.simpleblog.dto.NotificationListView;
import com.simpleblog.dto.NotificationView;
import com.simpleblog.entity.NotificationInbox;
import com.simpleblog.exception.InvalidNotificationException;
import com.simpleblog.exception.NotificationNotFoundException;
import com.simpleblog.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Window;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The signed-in user's notifications (architecture-for-notification, API). Only the published ones are seen; another user's, or one not
 * published yet, is not found. Listing and reading one do not mark it read: only a PUT does.
 */
@Service
public class NotificationService {

	private static final int DEFAULT_LIMIT = 20;

	private static final int MAX_LIMIT = 100;

	private final NotificationRepository repository;

	private final UserService userService;

	private final Clock clock;

	private final int pollSeconds;

	public NotificationService(NotificationRepository repository, UserService userService, Clock clock,
			@Value("${simpleblog.notification.poll-seconds:60}") int pollSeconds) {
		this.repository = repository;
		this.userService = userService;
		this.clock = clock;
		this.pollSeconds = pollSeconds;
	}

	@Transactional(readOnly = true)
	public NotificationCount unreadNotificationCount() {
		return new NotificationCount(this.repository.countUnread(viewerId()), this.pollSeconds);
	}

	/** The newest first, from {@code offset}; {@code hasNext} when one more matches after the page. */
	@Transactional(readOnly = true)
	public NotificationListView listOfNotifications(boolean unread, Integer limit, Integer offset) {
		int size = limitOf(limit);
		ScrollPosition from = positionAt(offsetOf(offset));
		Window<NotificationInbox> window = unread
				? this.repository.findWindowByUserIdAndPublishedDatetimeIsNotNullAndReadDatetimeIsNullOrderByCreatedDatetimeDescIdDesc(
						viewerId(), from, Limit.of(size + 1))
				: this.repository.findWindowByUserIdAndPublishedDatetimeIsNotNullOrderByCreatedDatetimeDescIdDesc(
						viewerId(), from, Limit.of(size + 1));
		List<NotificationInbox> rows = window.getContent();
		List<NotificationView> page = rows.stream().limit(size).map(NotificationView::of).toList();
		return new NotificationListView(page, rows.size() > size);
	}

	@Transactional(readOnly = true)
	public NotificationView notification(long id) {
		return NotificationView.of(publishedOf(id));
	}

	/** Read sets the read time, keeping the first one; unread clears it. Only the receiver gets here; another user's is not found. */
	@Transactional
	public NotificationView updateNotification(long id, Boolean read) {
		if (read == null) {
			throw new InvalidNotificationException("read is required and must be true or false");
		}
		if (read) {
			this.repository.markReadIfUnread(id, viewerId(), siteNow());
		}
		else {
			this.repository.markUnread(id, viewerId());
		}
		return NotificationView.of(publishedOf(id));
	}

	private NotificationInbox publishedOf(long id) {
		return this.repository.publishedOf(id, viewerId()).orElseThrow(() -> new NotificationNotFoundException(id));
	}

	private long viewerId() {
		return this.userService.currentViewerId();
	}

	private static int limitOf(Integer limit) {
		int value = limit == null ? DEFAULT_LIMIT : limit;
		if (value < 1 || value > MAX_LIMIT) {
			throw new InvalidNotificationException("limit must be from 1 to " + MAX_LIMIT);
		}
		return value;
	}

	/** Spring Data's offset position is the last seen row, so the first row of a page is the one after the position. */
	private static ScrollPosition positionAt(long offset) {
		return offset == 0 ? ScrollPosition.offset() : ScrollPosition.offset(offset - 1);
	}

	private static long offsetOf(Integer offset) {
		int value = offset == null ? 0 : offset;
		if (value < 0) {
			throw new InvalidNotificationException("offset must not be negative");
		}
		return value;
	}

	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
