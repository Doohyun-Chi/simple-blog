package com.simpleblog.entity;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Stores a set of {@link CirclePermission} as comma separated codes, such as {@code EDIT,PUBLISH}; an empty set is an empty
 * text. It is applied explicitly on the attributes that hold a set, not to every set.
 */
@Converter
public class CirclePermissionSetConverter implements AttributeConverter<Set<CirclePermission>, String> {

	@Override
	public String convertToDatabaseColumn(Set<CirclePermission> permissions) {
		return permissions == null ? "" : permissions.stream().map(CirclePermission::code).collect(Collectors.joining(","));
	}

	@Override
	public Set<CirclePermission> convertToEntityAttribute(String text) {
		if (text == null || text.isBlank()) {
			return CirclePermission.enumSetOf(Set.of());
		}
		return CirclePermission.enumSetOf(Arrays.stream(text.split(",")).map(CirclePermission::of).toList());
	}

}
