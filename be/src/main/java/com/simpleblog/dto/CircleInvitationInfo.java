package com.simpleblog.dto;

import java.time.LocalDateTime;

/** One invitation sent: the invited address and when it expires, in KST. */
public record CircleInvitationInfo(String email, LocalDateTime expiresDate) {
}
