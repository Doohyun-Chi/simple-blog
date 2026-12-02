package com.simpleblog.dto;

/** The version of a post after a save of one of its sections, as be/mcpapispec.yaml's {@code PostVersion}. */
public record McpPostVersion(String slug, long version) {
}
