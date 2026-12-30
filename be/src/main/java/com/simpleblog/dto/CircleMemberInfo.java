package com.simpleblog.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.simpleblog.entity.CircleMember;
import com.simpleblog.entity.CirclePermission;
import com.simpleblog.entity.CirclePermissionGroup;
import com.simpleblog.entity.CircleRole;

/**
 * A member of a circle as in be/apispec.yaml ({@code CircleMember}). {@code email} is present only when the requester is a Captain;
 * {@code joinedDate} is KST.
 */
public record CircleMemberInfo(Long userId, String nick, CircleRole role, CirclePermissionGroup permissionGroup,
		List<CirclePermission> permissions, LocalDateTime joinedDate, @JsonInclude(JsonInclude.Include.NON_NULL) String email) {

	/** The member with this nick name, and with the email only when it is given (a Captain's view). */
	public static CircleMemberInfo of(CircleMember member, String nick, String email) {
		return new CircleMemberInfo(member.userId(), nick, member.role(), member.permissionGroup(),
				List.copyOf(member.permissions()), member.joinedDate(), email);
	}

}
