package com.simpleblog.dto;

import java.util.List;

/** The answer of {@code GET /public/api/v1/hashtags}. */
public record HashtagList(List<Hashtag> hashtags) {
}
