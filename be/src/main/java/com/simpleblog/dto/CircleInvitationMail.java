package com.simpleblog.dto;

/** What an invitation mail holds: the invited address, the circle, the inviter's nick name and the token of the join link. */
public record CircleInvitationMail(String to, String circleName, String circleDescription, String inviterNick, String token) {
}
