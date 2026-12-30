package com.simpleblog.dto;

/** The co-editing setting of a post in a circle after the change, as in be/apispec.yaml ({@code CircleCoedit}). */
public record CircleCoedit(long postId, boolean allowCoedit) {
}
