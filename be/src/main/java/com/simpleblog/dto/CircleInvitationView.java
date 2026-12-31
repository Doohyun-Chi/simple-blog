package com.simpleblog.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * An invitation as its landing page shows it, with the requester's state. The description and the slug are left out when they do not
 * apply; the invited address is never part of it.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CircleInvitationView(String circleName, String circleDescription, String inviterNick, LocalDateTime expiresDate,
		CircleInvitationState viewerState, String circleSlug) {
}
