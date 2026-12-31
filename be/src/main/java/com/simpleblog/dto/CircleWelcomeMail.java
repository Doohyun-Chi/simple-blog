package com.simpleblog.dto;

/**
 * What a welcome mail is made of, sent to a member who was added: the member's id and address, the circle, and who added the
 * member, whose nick name is null when there is none.
 */
public record CircleWelcomeMail(long userId, String to, String slug, String circleName, String circleDescription, String adderNick) {
}
