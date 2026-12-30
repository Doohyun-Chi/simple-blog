package com.simpleblog.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores an {@link AuthorKind} as its code, USER or AGENT. */
@Converter(autoApply = true)
public class AuthorKindConverter implements AttributeConverter<AuthorKind, String> {

	@Override
	public String convertToDatabaseColumn(AuthorKind kind) {
		return kind == null ? null : kind.code();
	}

	@Override
	public AuthorKind convertToEntityAttribute(String code) {
		return code == null ? null : AuthorKind.of(code);
	}

}
