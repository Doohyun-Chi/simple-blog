package com.simpleblog.dto;

import java.util.List;

/** The highlights of a circle: its posts that readers like most, as summaries with the card data, as in be/apispec.yaml. */
public record CircleHighlightList(List<PostSummary> posts) {
}
