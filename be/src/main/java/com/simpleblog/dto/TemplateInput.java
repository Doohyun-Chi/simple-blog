package com.simpleblog.dto;

import com.simpleblog.component.TemplatePattern;

/**
 * The request body of creating a template in be/apispec.yaml. {@code sourceSlug} names the post or template to copy, or is null
 * for an empty template; {@code purpose}, {@code titlePattern} and {@code slugPattern} are optional. Any field may be null here;
 * the service rejects what is not allowed.
 */
public record TemplateInput(String sourceSlug, String name, String slug, String purpose, String titlePattern, String slugPattern) {

	/** A blank pattern is no pattern. */
	public TemplateInput {
		titlePattern = TemplatePattern.normalized(titlePattern);
		slugPattern = TemplatePattern.normalized(slugPattern);
	}

}
