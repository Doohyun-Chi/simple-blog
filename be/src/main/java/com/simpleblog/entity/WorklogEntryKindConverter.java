package com.simpleblog.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores a {@link WorklogEntryKind} as its code. */
@Converter(autoApply = true)
public class WorklogEntryKindConverter implements AttributeConverter<WorklogEntryKind, String> {

	@Override
	public String convertToDatabaseColumn(WorklogEntryKind value) {
		return value == null ? null : value.code();
	}

	@Override
	public WorklogEntryKind convertToEntityAttribute(String code) {
		return code == null ? null : WorklogEntryKind.of(code);
	}

}
