package com.simpleblog.dto;

import java.util.List;

/** The threads of a post, oldest first (be/apispec.yaml, {@code CommentThreadList}). */
public record CommentThreadList(List<CommentThread> threads) {
}
