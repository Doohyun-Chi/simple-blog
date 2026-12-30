package com.simpleblog.dto;

/** The request body of resolving or reopening a thread (be/apispec.yaml, {@code CommentUpdateInput}); {@code resolved} is required. */
public record CommentUpdateInput(Boolean resolved) {
}
