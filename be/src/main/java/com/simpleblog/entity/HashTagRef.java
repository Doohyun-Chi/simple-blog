package com.simpleblog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

/** The {@code TB_HASHTAG_REF} table of DBSCHEMA.md: a post that carries a tag. The rows are written by statements of the repository only. */
@Entity
@Table(name = "TB_HASHTAG_REF")
@IdClass(HashTagRefId.class)
public class HashTagRef {

	@Id
	@Column(name = "TAG_ID")
	private Long tagId;

	@Id
	@Column(name = "POST_ID")
	private Long postId;

	protected HashTagRef() {
	}

}
