package com.simpleblog.dto;

/** The unread count and the seconds until the next ask, the {@code NotificationUnreadCount} schema. */
public record NotificationCount(long count, int nextPollSeconds) {
}
