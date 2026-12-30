package com.simpleblog.dto;

/** The circle a post is linked to when it is linked to exactly one: its slug and the co-editing setting of that link. */
public record SoleCircle(String slug, boolean allowCoedit) {
}
