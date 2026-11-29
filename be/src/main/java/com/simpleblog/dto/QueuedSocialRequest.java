package com.simpleblog.dto;

/**
 * A request taken from the queue: the request, the handle that deletes it from the queue once it is dealt with, and how many
 * times the queue has handed it out, this time included.
 */
public record QueuedSocialRequest(SocialRequest request, String handle, int receiveCount) {
}
