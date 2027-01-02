package com.simpleblog.dto;

import java.time.LocalDateTime;

import com.simpleblog.entity.NotificationInbox;

/**
 * One notification as the API answers it (the {@code Notification} schema). {@code readDate} is null while unread; the dates are the
 * site's local time, as in {@link PostBody}.
 */
public record NotificationView(long id, String title, String message, LocalDateTime createdDate, LocalDateTime readDate) {

	public static NotificationView of(NotificationInbox alert) {
		return new NotificationView(alert.id(), alert.title(), alert.message(), alert.createdDatetime(), alert.readDatetime());
	}

}
