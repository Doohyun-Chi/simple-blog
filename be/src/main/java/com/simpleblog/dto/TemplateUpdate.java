package com.simpleblog.dto;

import com.simpleblog.component.TemplatePattern;

/**
 * The request body of changing a template in be/apispec.yaml. It replaces all of it: a null purpose or pattern removes it.
 */
public record TemplateUpdate(String name, String purpose, String titlePattern, String slugPattern) {

	/** A blank pattern is no pattern. */
	public TemplateUpdate {
		titlePattern = TemplatePattern.normalized(titlePattern);
		slugPattern = TemplatePattern.normalized(slugPattern);
	}

}
