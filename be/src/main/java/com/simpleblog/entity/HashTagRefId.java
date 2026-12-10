package com.simpleblog.entity;

import java.io.Serializable;

/** The primary key of {@link HashTagRef}: the tag and the post. */
public record HashTagRefId(Long tagId, Long postId) implements Serializable {
}
