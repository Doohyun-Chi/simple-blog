package com.simpleblog.dto;

/** The body of a read or unread change; {@code read} is null when it is missing, which is refused. */
public record NotificationUpdate(Boolean read) {
}
