package com.simpleblog.dto;

import java.time.LocalDateTime;

/**
 * What an invitation mail holds: the invited address, the circle, the inviter's nick name, the token of the join link and when the
 * link stops working.
 */
public record CircleInvitationMail(String to, String circleName, String circleDescription, String inviterNick, String token,
		LocalDateTime expires) {
}
