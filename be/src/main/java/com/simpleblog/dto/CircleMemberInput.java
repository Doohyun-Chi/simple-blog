package com.simpleblog.dto;

import java.util.List;

import com.simpleblog.entity.CirclePermission;
import com.simpleblog.entity.CirclePermissionGroup;

/**
 * The request body of adding a member, as in be/apispec.yaml ({@code CircleMemberInput}). A missing group means EDITOR and missing
 * permissions mean none; the member is added as Crew.
 */
public record CircleMemberInput(Long userId, CirclePermissionGroup permissionGroup, List<CirclePermission> permissions) {
}
