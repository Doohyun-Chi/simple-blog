package com.simpleblog.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores an {@link AuditChannel} as its code, WEB or MCP. */
@Converter(autoApply = true)
public class AuditChannelConverter implements AttributeConverter<AuditChannel, String> {

	@Override
	public String convertToDatabaseColumn(AuditChannel channel) {
		return channel == null ? null : channel.code();
	}

	@Override
	public AuditChannel convertToEntityAttribute(String code) {
		return code == null ? null : AuditChannel.of(code);
	}

}
