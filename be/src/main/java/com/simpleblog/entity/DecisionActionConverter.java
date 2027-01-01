package com.simpleblog.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores a {@link DecisionAction} as its code, such as APPROVE. */
@Converter(autoApply = true)
public class DecisionActionConverter implements AttributeConverter<DecisionAction, String> {

	@Override
	public String convertToDatabaseColumn(DecisionAction action) {
		return action == null ? null : action.code();
	}

	@Override
	public DecisionAction convertToEntityAttribute(String code) {
		return code == null ? null : DecisionAction.of(code);
	}

}
