package com.simpleblog.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores a {@link WorklogStage} as its code. */
@Converter(autoApply = true)
public class WorklogStageConverter implements AttributeConverter<WorklogStage, String> {

	@Override
	public String convertToDatabaseColumn(WorklogStage value) {
		return value == null ? null : value.code();
	}

	@Override
	public WorklogStage convertToEntityAttribute(String code) {
		return code == null ? null : WorklogStage.of(code);
	}

}
