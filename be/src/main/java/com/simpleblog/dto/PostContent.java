package com.simpleblog.dto;

/** The content of a post with the version it was saved at, what the post processing reads. */
public record PostContent(String content, Long version) {
}
