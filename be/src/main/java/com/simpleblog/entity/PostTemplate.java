package com.simpleblog.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * The {@code TB_POST_TEMPLATE} table, see be/DBSCHEMA.md: what the template list shows of a row of TB_POST whose type is
 * {@link PostType#TEMPLATE}, so the list never reads TB_POST. Slug, status, author and modification time are copies of that
 * row's, taken by {@link #follow} whenever it is saved. The modification time is KST.
 */
@Entity
@Table(name = "TB_POST_TEMPLATE", uniqueConstraints = @UniqueConstraint(name = "UK_TB_POST_TEMPLATE_SLUG", columnNames = "SLUG"))
public class PostTemplate {

	@Id
	@Column(name = "POST_ID")
	private Long postId;

	@Column(name = "SLUG")
	private String slug;

	@Column(name = "STATUS")
	private PostStatus status;

	@Column(name = "AUTHOR_ID")
	private Long authorId;

	@Column(name = "TEMPLATE_NAME")
	private String name;

	@Column(name = "PURPOSE")
	private String purpose;

	@Column(name = "TITLE_PATTERN")
	private String titlePattern;

	@Column(name = "SLUG_PATTERN")
	private String slugPattern;

	@Column(name = "MODIFIED_DATETIME")
	private LocalDateTime modifiedAt;

	protected PostTemplate() {
	}

	/** The row of a template just saved; the purpose and the patterns may be null. */
	public static PostTemplate of(Post template, String name, String purpose, String titlePattern, String slugPattern) {
		PostTemplate row = new PostTemplate();
		row.postId = template.id();
		row.authorId = template.authorId();
		row.change(name, purpose, titlePattern, slugPattern);
		row.follow(template);
		return row;
	}

	/** Copies the slug, status and modification time of the template's TB_POST row, after it is saved. */
	public void follow(Post template) {
		this.slug = template.slug();
		this.status = template.status();
		this.modifiedAt = template.modifiedAt();
	}

	/** Replaces the name, the purpose and the patterns; all but the name may be null. */
	public void change(String name, String purpose, String titlePattern, String slugPattern) {
		this.name = name;
		this.purpose = purpose;
		this.titlePattern = titlePattern;
		this.slugPattern = slugPattern;
	}

	public Long postId() {
		return this.postId;
	}

	public String slug() {
		return this.slug;
	}

	public PostStatus status() {
		return this.status;
	}

	public Long authorId() {
		return this.authorId;
	}

	public String name() {
		return this.name;
	}

	/** Null when none was given. */
	public String purpose() {
		return this.purpose;
	}

	/** The title a new post starts with, with placeholders; null when none. */
	public String titlePattern() {
		return this.titlePattern;
	}

	/** The slug a new post starts with, with placeholders; null when none. */
	public String slugPattern() {
		return this.slugPattern;
	}

	/** KST. */
	public LocalDateTime modifiedAt() {
		return this.modifiedAt;
	}

}
