package com.simpleblog.dto;

import com.simpleblog.entity.CircleMember;

/**
 * A membership with the sign-in email and the nick name of its user, as the member list reads them in one query. The nick is null
 * until the user sets one, and the email is never sent to a requester who is not a Captain.
 */
public record CircleMemberRow(CircleMember member, String email, String nick) {
}
