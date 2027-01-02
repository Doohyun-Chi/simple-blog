package com.simpleblog.dto;

import java.util.List;

/** A page of notifications, newest first, and whether a match follows it (the {@code NotificationList} schema). */
public record NotificationListView(List<NotificationView> notifications, boolean hasNext) {
}
