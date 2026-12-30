package com.simpleblog.dto;

import java.util.List;

/** A root comment with its replies, oldest first (be/apispec.yaml, {@code CommentThread}). */
public record CommentThread(Comment comment, List<Comment> replies) {
}
