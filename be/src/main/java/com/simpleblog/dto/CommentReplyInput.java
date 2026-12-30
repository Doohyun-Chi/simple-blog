package com.simpleblog.dto;

/** The request body of a reply to a root comment (be/apispec.yaml, {@code CommentReplyInput}). */
public record CommentReplyInput(String comment) {
}
