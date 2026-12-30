package com.simpleblog.dto;

/**
 * The request body of creating a circle, as in be/apispec.yaml ({@code CircleInput}). A missing {@code allowCoedit} means false;
 * the other checks are made by CircleService.
 */
public record CircleInput(String slug, String name, String desc, Boolean allowCoedit) {
}
