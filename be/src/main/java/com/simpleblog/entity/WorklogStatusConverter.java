package com.simpleblog.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores a {@link WorklogStatus} as its code. */
@Converter(autoApply = true)
public class WorklogStatusConverter implements AttributeConverter<WorklogStatus, String> {

	@Override
	public String convertToDatabaseColumn(WorklogStatus value) {
		return value == null ? null : value.code();
	}

	@Override
	public WorklogStatus convertToEntityAttribute(String code) {
		return code == null ? null : WorklogStatus.of(code);
	}

}
