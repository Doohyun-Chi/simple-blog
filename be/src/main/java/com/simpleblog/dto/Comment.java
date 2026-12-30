package com.simpleblog.dto;

import java.time.LocalDateTime;

import com.simpleblog.entity.AuthorKind;

/**
 * One comment as be/apispec.yaml describes it ({@code Comment}). A root carries its {@code anchorUrl} and {@code anchorText}, both null
 * for a reply; {@code resolved} of a reply is the state of its root. {@code author} is the nick name, null when none is set.
 */
public record Comment(Long id, Long parentId, String anchorUrl, String anchorText, AuthorKind authorKind, String author, String comment,
		boolean resolved, boolean mine, LocalDateTime createdDate) {
}
