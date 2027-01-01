package com.simpleblog.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores a {@link DecisionChannel} as its code, such as CONSOLE. */
@Converter(autoApply = true)
public class DecisionChannelConverter implements AttributeConverter<DecisionChannel, String> {

	@Override
	public String convertToDatabaseColumn(DecisionChannel channel) {
		return channel == null ? null : channel.code();
	}

	@Override
	public DecisionChannel convertToEntityAttribute(String code) {
		return code == null ? null : DecisionChannel.of(code);
	}

}
