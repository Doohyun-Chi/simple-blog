package com.simpleblog.dto;

import java.util.List;

/** The invitations sent, one per unique address. */
public record CircleInvitationList(List<CircleInvitationInfo> invitations) {
}
