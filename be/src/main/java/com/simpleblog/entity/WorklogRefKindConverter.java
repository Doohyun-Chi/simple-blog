package com.simpleblog.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores a {@link WorklogRefKind} as its code. */
@Converter(autoApply = true)
public class WorklogRefKindConverter implements AttributeConverter<WorklogRefKind, String> {

	@Override
	public String convertToDatabaseColumn(WorklogRefKind value) {
		return value == null ? null : value.code();
	}

	@Override
	public WorklogRefKind convertToEntityAttribute(String code) {
		return code == null ? null : WorklogRefKind.of(code);
	}

}
