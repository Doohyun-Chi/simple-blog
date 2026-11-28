package com.simpleblog.dto;

import com.simpleblog.entity.SourceType;

/** An image of a post with its source made simple for an AI reader, as {@code PostDiagram} in be/mcpapispec.yaml. */
public record PostDiagram(String slug, SourceType sourceType, String simplified) {
}
