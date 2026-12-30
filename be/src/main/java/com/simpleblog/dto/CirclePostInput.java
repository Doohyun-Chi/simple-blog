package com.simpleblog.dto;

/** The post to list in a circle, as in be/apispec.yaml: its id, which must be the requester's own post. */
public record CirclePostInput(Long postId) {
}
