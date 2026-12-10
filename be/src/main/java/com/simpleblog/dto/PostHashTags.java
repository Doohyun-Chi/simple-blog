package com.simpleblog.dto;

/** The hash tags of a post as the row has them, null when it has none, with the version they belong to. */
public record PostHashTags(Long id, Long version, String hashTags) {
}
