package com.simpleblog.dto;

/** Where a comment link leads: the slug of its post and the id of its root comment (be/apispec.yaml, {@code CommentLocation}). */
public record CommentLocation(String postSlug, long threadId) {
}
