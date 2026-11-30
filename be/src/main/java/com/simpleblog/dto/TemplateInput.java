package com.simpleblog.dto;

/**
 * The request body of creating a template in be/apispec.yaml. {@code sourceSlug} names the post or template to copy, or is null
 * for an empty template; {@code purpose} is optional. Any field may be null here; the service rejects what is not allowed.
 */
public record TemplateInput(String sourceSlug, String name, String slug, String purpose) {
}
