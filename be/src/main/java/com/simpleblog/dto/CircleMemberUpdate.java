package com.simpleblog.dto;

import java.util.List;

import com.simpleblog.entity.CirclePermission;
import com.simpleblog.entity.CirclePermissionGroup;
import com.simpleblog.entity.CircleRole;

/** The request body of changing a member, as in be/apispec.yaml ({@code CircleMemberUpdate}). All three fields are required. */
public record CircleMemberUpdate(CircleRole role, CirclePermissionGroup permissionGroup, List<CirclePermission> permissions) {
}
