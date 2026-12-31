package com.simpleblog.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.simpleblog.entity.Circle;
import com.simpleblog.entity.CircleMember;
import com.simpleblog.entity.CirclePermission;
import com.simpleblog.entity.CirclePermissionGroup;
import com.simpleblog.entity.CircleRole;

/**
 * A circle as in be/apispec.yaml ({@code Circle}), with the requester's own membership: the role, the group and the effective
 * permissions. {@code createdDate} is KST.
 */
public record CircleInfo(Long id, String slug, String name, String desc, boolean allowCoedit, LocalDateTime createdDate,
		CircleRole myRole, CirclePermissionGroup myPermissionGroup, List<CirclePermission> myPermissions) {

	public static CircleInfo of(Circle circle, CircleMember member) {
		return new CircleInfo(circle.id(), circle.slug(), circle.name(), circle.description(), circle.allowCoedit(),
				circle.createdDate(), member.role(), member.permissionGroup(), List.copyOf(member.effectivePermissions()));
	}

}
