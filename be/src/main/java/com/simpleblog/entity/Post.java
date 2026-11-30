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
 * The {@code TB_POST} table, see be/DBSCHEMA.md. Pages are rows of {@link PostType#PAGE} and posts are rows of
 * {@link PostType#POST}. The datetimes are UTC; readers get them converted to the site's local time where the API
 * says so. The publish time is when the row was first published, kept when it goes back to draft; null until then.
 * <p>
 * Rows are only ever created as drafts of type post ({@link #draftOf}) or template ({@link #templateOf}) and revised in
 * title, slug and content ({@link #revise}).
 */
@Entity
@Table(name = "TB_POST", uniqueConstraints = @UniqueConstraint(name = "IDX_TB_POST_SLUG", columnNames = "SLUG"))
public class Post {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "AUTHOR_ID")
	private Long authorId;

	@Column(name = "AUTHOR_NICK")
	private String authorNick;

	@Column(name = "TITLE")
	private String title;

	@Column(name = "CONTENT")
	private String content;

	@Column(name = "SLUG")
	private String slug;

	@Column(name = "TYPE")
	private PostType type;

	@Column(name = "STATUS")
	private PostStatus status;

	@Column(name = "HASH_TAGS")
	private String hashTags;

	@Column(name = "CREATED_DATETIME")
	private LocalDateTime createdAt;

	@Column(name = "PUBLISHED_DATETIME")
	private LocalDateTime publishedAt;

	@Column(name = "MODIFIED_DATETIME")
	private LocalDateTime modifiedAt;

	protected Post() {
	}

	/** A new draft post. The slug is the stored form; see SlugEncoder. {@code utcNow} is both of its times. */
	public static Post draftOf(long authorId, String title, String slug, String content, String hashTags,
			LocalDateTime utcNow) {
		Post post = new Post();
		post.authorId = authorId;
		post.type = PostType.POST;
		post.status = PostStatus.DRAFT;
		post.createdAt = utcNow;
		post.revise(title, slug, content, hashTags, utcNow);
		return post;
	}

	/** A new draft template, which starts new posts; otherwise like {@link #draftOf}. */
	public static Post templateOf(long authorId, String title, String slug, String content, String hashTags,
			LocalDateTime utcNow) {
		Post template = draftOf(authorId, title, slug, content, hashTags, utcNow);
		template.type = PostType.TEMPLATE;
		return template;
	}

	/** Records the author's nick name as it is when the post is saved, null when the author has set none. */
	public void signedAs(String nick) {
		this.authorNick = nick;
	}

	/**
	 * Sets the status, which the service has checked to be one a client may set (see PostStatus#settable). The first move to
	 * {@link PostStatus#PUBLISH} records {@code utcNow} as the publish time; it stays when the row goes back to draft.
	 */
	public void moveTo(PostStatus status, LocalDateTime utcNow) {
		this.status = status;
		if (status == PostStatus.PUBLISH && this.publishedAt == null) {
			this.publishedAt = utcNow;
		}
	}

	/**
	 * Replaces title, slug and content and records the modification time. The status stays as it is, and so do the
	 * hash tags when none are given (null).
	 */
	public void revise(String title, String slug, String content, String hashTags, LocalDateTime utcNow) {
		if (hashTags != null) {
			this.hashTags = hashTags;
		}
		this.title = title;
		this.slug = slug;
		this.content = content;
		this.modifiedAt = utcNow;
	}

	/** Whether the user with this id may update and delete the row: its author, whatever its type. */
	public boolean editableBy(long userId) {
		return this.authorId != null && this.authorId == userId;
	}

	public Long id() {
		return this.id;
	}

	public Long authorId() {
		return this.authorId;
	}

	/** The author's nick name when the post was last saved; null when there was none. */
	public String authorNick() {
		return this.authorNick;
	}

	public String title() {
		return this.title;
	}

	public String content() {
		return this.content;
	}

	public String slug() {
		return this.slug;
	}

	public PostType type() {
		return this.type;
	}

	public PostStatus status() {
		return this.status;
	}

	/** Comma separated, without the # prefix; null when the row has none. */
	public String hashTags() {
		return this.hashTags;
	}

	/** UTC. */
	public LocalDateTime createdAt() {
		return this.createdAt;
	}

	/** UTC; null for a row never published. */
	public LocalDateTime publishedAt() {
		return this.publishedAt;
	}

	/** UTC. */
	public LocalDateTime modifiedAt() {
		return this.modifiedAt;
	}

}
