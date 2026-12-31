package com.simpleblog.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The {@code TB_POST_INLINE_COMMENT} table: a root comment made on a text of a circle post, or a reply to a root. A root carries its
 * {@code anchorKey} (null once the comment is a comment on the whole post); a reply has {@code parentId} and no anchor. Only a root's
 * {@code resolved} is kept: a reply shows the state of its root. {@code postId}, {@code parentId} and {@code authorId} are logical
 * references; {@code createdAt} is KST.
 */
@Entity
@Table(name = "TB_POST_INLINE_COMMENT")
public class PostInlineComment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "POST_ID")
	private Long postId;

	@Column(name = "PARENT_ID")
	private Long parentId;

	@Column(name = "ANCHOR_KEY", length = 64)
	private String anchorKey;

	@Column(name = "ANCHOR_TEXT", length = 1000)
	private String anchorText;

	@Column(name = "AUTHOR_KIND", length = 10)
	private AuthorKind authorKind;

	@Column(name = "AUTHOR_ID")
	private Long authorId;

	@Column(name = "COMMENT", length = 4000, nullable = false)
	private String comment;

	@Column(name = "RESOLVED")
	private boolean resolved;

	@Column(name = "CREATED_DATETIME")
	private LocalDateTime createdAt;

	protected PostInlineComment() {
	}

	/** A root comment on the text {@code anchorText}, whose comment link is {@code anchorKey}. */
	public static PostInlineComment root(long postId, String anchorKey, String anchorText, AuthorKind kind, long authorId, String comment,
			LocalDateTime now) {
		PostInlineComment created = new PostInlineComment();
		created.postId = postId;
		created.anchorKey = anchorKey;
		created.anchorText = anchorText;
		created.authorKind = kind;
		created.authorId = authorId;
		created.comment = comment;
		created.createdAt = now;
		return created;
	}

	/**
	 * A copy of a comment on another post: the same author, time, text and resolved state, under the anchor key and parent given. A copy
	 * of a root keeps its time, so the copy shows the same thread (architecture-for-circle, createPostCopy).
	 */
	public static PostInlineComment copyOf(long postId, String anchorKey, Long parentId, PostInlineComment from) {
		PostInlineComment copy = root(postId, anchorKey, from.anchorText, from.authorKind, from.authorId, from.comment, from.createdAt);
		copy.parentId = parentId;
		copy.resolved = from.resolved;
		return copy;
	}

	/** A reply to the root comment {@code parentId}; it carries no anchor and no state of its own. */
	public static PostInlineComment reply(long postId, long parentId, AuthorKind kind, long authorId, String comment, LocalDateTime now) {
		PostInlineComment created = root(postId, null, null, kind, authorId, comment, now);
		created.parentId = parentId;
		return created;
	}

	/** The comment is no longer on a text of the body: it becomes a comment on the whole post, its anchor text kept. */
	public void detachAnchor() {
		this.anchorKey = null;
	}

	public void resolve(boolean resolved) {
		this.resolved = resolved;
	}

	public Long id() {
		return this.id;
	}

	public Long postId() {
		return this.postId;
	}

	public Long parentId() {
		return this.parentId;
	}

	public String anchorKey() {
		return this.anchorKey;
	}

	public String anchorText() {
		return this.anchorText;
	}

	public AuthorKind authorKind() {
		return this.authorKind;
	}

	public long authorId() {
		return this.authorId;
	}

	public String comment() {
		return this.comment;
	}

	public boolean resolved() {
		return this.resolved;
	}

	public LocalDateTime createdAt() {
		return this.createdAt;
	}

}
