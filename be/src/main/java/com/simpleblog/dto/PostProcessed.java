package com.simpleblog.dto;

/** A post was taken off the queue and processed: {@code failed} is true when it was not written because of an error. */
public record PostProcessed(Long postId, boolean failed) {
}
