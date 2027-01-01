package com.simpleblog.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores a {@link DecisionStatus} as its code, such as DECIDED. */
@Converter(autoApply = true)
public class DecisionStatusConverter implements AttributeConverter<DecisionStatus, String> {

	@Override
	public String convertToDatabaseColumn(DecisionStatus status) {
		return status == null ? null : status.code();
	}

	@Override
	public DecisionStatus convertToEntityAttribute(String code) {
		return code == null ? null : DecisionStatus.of(code);
	}

}
