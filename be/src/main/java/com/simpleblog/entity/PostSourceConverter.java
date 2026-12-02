package com.simpleblog.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores a {@link PostSource} as its code; a row saved before the source was recorded stays null. */
@Converter(autoApply = true)
public class PostSourceConverter implements AttributeConverter<PostSource, String> {

	@Override
	public String convertToDatabaseColumn(PostSource source) {
		return source == null ? null : source.code();
	}

	@Override
	public PostSource convertToEntityAttribute(String code) {
		return code == null ? null : PostSource.of(code);
	}

}
