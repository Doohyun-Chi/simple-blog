package com.simpleblog.entity;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * A permission group defined by the system (the architecture of the circle, Role & Permission): ALL has every permission, EDITOR the
 * editing ones and READER the discussion ones. SHARE is in the groups of this stage but nothing grants or checks it yet.
 */
public enum CirclePermissionGroup {

	ALL("ALL", EnumSet.allOf(CirclePermission.class)),
	EDITOR("EDITOR", EnumSet.of(CirclePermission.PUBLISH, CirclePermission.EDIT, CirclePermission.COMMENT, CirclePermission.VIEW,
			CirclePermission.SHARE)),
	READER("READER", EnumSet.of(CirclePermission.COMMENT, CirclePermission.VIEW, CirclePermission.SHARE));

	private final String code;

	private final Set<CirclePermission> permissions;

	CirclePermissionGroup(String code, Set<CirclePermission> permissions) {
		this.code = code;
		this.permissions = Collections.unmodifiableSet(permissions);
	}

	@JsonValue
	public String code() {
		return this.code;
	}

	/** The permissions the group gives. */
	public Set<CirclePermission> permissions() {
		return this.permissions;
	}

	/** The group with exactly this stored code; any other value means a row this application does not know. */
	public static CirclePermissionGroup of(String code) {
		return Arrays.stream(values())
			.filter((group) -> group.code.equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown circle permission group: " + code));
	}

}
