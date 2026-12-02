package com.simpleblog.dto;

import java.util.List;

/** The answer of {@code GET /public/api/v1/highlights}, best liked first. */
public record HighlightList(List<PostHighlight> posts) {
}
