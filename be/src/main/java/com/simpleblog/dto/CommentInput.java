package com.simpleblog.dto;

/**
 * The request body of adding a root comment (be/apispec.yaml, {@code CommentInput}). {@code version} is the version the client read,
 * {@code position} the offset of {@code anchorText} in the body when the client gives it. Required fields are checked by the service.
 */
public record CommentInput(Long version, String anchorText, Integer position, String comment) {
}
