package com.simpleblog.dto;

import java.time.LocalDateTime;

import com.simpleblog.entity.PostStatus;

/** A saved version of a post in its history as in be/apispec.yaml: {@code saved} is the timestamp of the file, in the site's local time (KST). */
public record PostHistoryEntry(long version, PostStatus status, LocalDateTime saved) {
}
