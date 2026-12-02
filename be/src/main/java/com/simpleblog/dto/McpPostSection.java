package com.simpleblog.dto;

import java.util.List;

/** One section of a post with the version of the whole post and the diagrams it shows, as be/mcpapispec.yaml's {@code PostSection}. */
public record McpPostSection(String slug, long version, String heading, String content, List<PostDiagram> diagrams) {
}
