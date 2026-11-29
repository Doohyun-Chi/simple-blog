package com.simpleblog.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/** The likes of a post as in be/apispec.yaml ({@code PostLike}); {@code applied} only when an issued key was asked about. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PostLike(int count, boolean liked, Boolean applied) {
}
