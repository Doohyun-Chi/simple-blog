package com.simpleblog.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores an {@link IntegrationType} as its code, the same text the column held from the start. */
@Converter(autoApply = true)
public class IntegrationTypeConverter implements AttributeConverter<IntegrationType, String> {

	@Override
	public String convertToDatabaseColumn(IntegrationType type) {
		return type == null ? null : type.code();
	}

	@Override
	public IntegrationType convertToEntityAttribute(String code) {
		return code == null ? null : IntegrationType.of(code);
	}

}
