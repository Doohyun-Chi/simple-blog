package com.simpleblog.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores a {@link StallReason} as its code. */
@Converter(autoApply = true)
public class StallReasonConverter implements AttributeConverter<StallReason, String> {

	@Override
	public String convertToDatabaseColumn(StallReason value) {
		return value == null ? null : value.code();
	}

	@Override
	public StallReason convertToEntityAttribute(String code) {
		return code == null ? null : StallReason.of(code);
	}

}
