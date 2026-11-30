package com.simpleblog.dto;

/** The request body of changing a template's name and purpose in be/apispec.yaml; a null purpose removes it. */
public record TemplateUpdate(String name, String purpose) {
}
