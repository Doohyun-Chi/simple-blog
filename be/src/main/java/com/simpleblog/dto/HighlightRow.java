package com.simpleblog.dto;

import com.simpleblog.entity.Post;

/** A published post with its number of likes, as the highlights query reads it. */
public record HighlightRow(Post post, int likes) {
}
