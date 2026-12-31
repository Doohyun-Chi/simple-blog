package com.simpleblog.dto;

/**
 * The request body of changing a circle, as in be/apispec.yaml ({@code CircleUpdate}). {@code allowCoedit} is required; the other
 * checks are made by CircleService.
 */
public record CircleUpdate(String name, String desc, Boolean allowCoedit) {
}
