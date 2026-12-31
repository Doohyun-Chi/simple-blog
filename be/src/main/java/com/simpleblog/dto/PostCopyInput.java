package com.simpleblog.dto;

/**
 * The body of copying a post to a circle (be/apispec.yaml, createPostCopy). Every field is required; a missing one is 400.
 * {@code slug} is the slug of the copy, under the rule of {@link PostInput}.
 */
public record PostCopyInput(String circleSlug, String slug, Boolean includeComments) {
}
