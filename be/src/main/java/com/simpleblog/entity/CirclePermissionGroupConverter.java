package com.simpleblog.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores a {@link CirclePermissionGroup} as its code in TB_CIRCLE_MEMBER.PERMISSION_GROUP. */
@Converter(autoApply = true)
public class CirclePermissionGroupConverter implements AttributeConverter<CirclePermissionGroup, String> {

	@Override
	public String convertToDatabaseColumn(CirclePermissionGroup group) {
		return group == null ? null : group.code();
	}

	@Override
	public CirclePermissionGroup convertToEntityAttribute(String code) {
		return code == null ? null : CirclePermissionGroup.of(code);
	}

}
