package com.simpleblog.dto;

/** A post, page or template was deleted in the transaction that publishes this; what belongs to it elsewhere is removed once it commits. */
public record PostDeleted(Long postId) {
}
