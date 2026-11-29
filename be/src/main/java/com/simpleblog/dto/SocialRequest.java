package com.simpleblog.dto;

import java.time.Instant;

import com.simpleblog.entity.SocialAction;

/**
 * A like or its cancellation as it travels on the queue: who asked about which post, the key the backend issued for it and
 * when it was asked. It holds ids only, so the message stays small.
 */
public record SocialRequest(long postId, long userId, String issuedKey, SocialAction action, Instant requestedAt) {
}
