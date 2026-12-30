package com.simpleblog.dto;

/**
 * The answer to adding a root comment (be/apispec.yaml, {@code CommentCreation}): the comment, and the version of the post, which a
 * comment does not change.
 */
public record CommentCreation(Comment comment, long version) {
}
