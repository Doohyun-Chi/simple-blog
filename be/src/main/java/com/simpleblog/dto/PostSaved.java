package com.simpleblog.dto;

/** A post or page was saved or must be processed again: the event the post processing consumes. It carries the id only; the consumer reads the content. */
public record PostSaved(Long postId) {
}
