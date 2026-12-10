package com.simpleblog.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * The {@code TB_HASHTAG} table of DBSCHEMA.md: a hash tag as a word, the spelling it was first saved with, and its key, that word in lower
 * case, which the lookups and the uniqueness use. {@code refCount} is changed by statements of the repository only, never through this
 * entity. The datetime is KST.
 */
@Entity
@Table(name = "TB_HASHTAG", uniqueConstraints = @UniqueConstraint(name = "UK_TB_HASHTAG_TAG_KEY", columnNames = "TAG_KEY"))
public class HashTag {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "TAG_WORD", nullable = false, length = 200)
	private String word;

	@Column(name = "TAG_KEY", nullable = false, length = 200)
	private String tagKey;

	@Column(name = "REF_COUNT", nullable = false)
	private int refCount;

	@Column(name = "CREATED_DATETIME")
	private LocalDateTime createdAt;

	protected HashTag() {
	}

	/** A tag no post carries yet. */
	public static HashTag of(String word, String tagKey, LocalDateTime now) {
		HashTag tag = new HashTag();
		tag.word = word;
		tag.tagKey = tagKey;
		tag.createdAt = now;
		return tag;
	}

	public Long id() {
		return this.id;
	}

}
