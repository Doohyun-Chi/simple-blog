package com.simpleblog.entity;

import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonValue;

/** One permission of a circle (the architecture of the circle, Role & Permission). The code is the stored and the JSON form. */
public enum CirclePermission {

	VIEW("VIEW"), COMMENT("COMMENT"), EDIT("EDIT"), PUBLISH("PUBLISH"), INVITE("INVITE"), ADD("ADD"), REMOVE("REMOVE"), SHARE("SHARE");

	private final String code;

	CirclePermission(String code) {
		this.code = code;
	}

	@JsonValue
	public String code() {
		return this.code;
	}

	/** The permission with exactly this stored code; any other value means a row this application does not know. */
	public static CirclePermission of(String code) {
		return Arrays.stream(values())
			.filter((permission) -> permission.code.equals(code))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown circle permission: " + code));
	}

	/** The permissions of these, as a set in the enum's order. */
	public static Set<CirclePermission> enumSetOf(Collection<CirclePermission> permissions) {
		EnumSet<CirclePermission> set = EnumSet.noneOf(CirclePermission.class);
		set.addAll(permissions);
		return set;
	}

}
