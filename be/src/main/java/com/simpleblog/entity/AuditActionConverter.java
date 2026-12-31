package com.simpleblog.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores an {@link AuditAction} as its code, such as POST_UPDATE. */
@Converter(autoApply = true)
public class AuditActionConverter implements AttributeConverter<AuditAction, String> {

	@Override
	public String convertToDatabaseColumn(AuditAction action) {
		return action == null ? null : action.code();
	}

	@Override
	public AuditAction convertToEntityAttribute(String code) {
		return code == null ? null : AuditAction.of(code);
	}

}
