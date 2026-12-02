package com.simpleblog.dto;

import java.time.LocalDateTime;

/** A published post as the feed query reads it: the stored slug and the times of the table (KST). */
public record FeedRow(String title, String slug, LocalDateTime publishedAt, LocalDateTime modifiedAt) {
}
