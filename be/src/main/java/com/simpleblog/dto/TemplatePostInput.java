package com.simpleblog.dto;

/** The request body of starting a new post from a template in be/apispec.yaml: the new post's title and slug. */
public record TemplatePostInput(String title, String slug) {
}
