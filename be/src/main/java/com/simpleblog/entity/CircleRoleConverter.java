package com.simpleblog.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores a {@link CircleRole} as its code in TB_CIRCLE_MEMBER.ROLE. */
@Converter(autoApply = true)
public class CircleRoleConverter implements AttributeConverter<CircleRole, String> {

	@Override
	public String convertToDatabaseColumn(CircleRole role) {
		return role == null ? null : role.code();
	}

	@Override
	public CircleRole convertToEntityAttribute(String code) {
		return code == null ? null : CircleRole.of(code);
	}

}
