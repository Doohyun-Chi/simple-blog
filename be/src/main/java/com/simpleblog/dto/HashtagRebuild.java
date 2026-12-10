package com.simpleblog.dto;

/** The answer of {@code PUT /internal/api/v1/hashtags}: the posts that were read and the tags there are after the rebuild. */
public record HashtagRebuild(int postCount, int tagCount) {
}
