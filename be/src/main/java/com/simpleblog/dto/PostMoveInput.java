package com.simpleblog.dto;

/** The body of moving a post to another circle (be/apispec.yaml, movePost). Every field is required; a missing one is 400. */
public record PostMoveInput(String circleSlug, Boolean includeComments, Long version) {
}
