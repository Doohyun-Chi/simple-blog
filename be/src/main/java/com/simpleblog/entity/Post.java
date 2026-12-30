package com.simpleblog.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.ColumnDefault;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.persistence.UniqueConstraint;

/**
 * The {@code TB_POST} table, see be/DBSCHEMA.md. Pages are rows of {@link PostType#PAGE} and posts are rows of
 * {@link PostType#POST}. The datetimes are KST (Asia/Seoul), the site's local time, and the API shows them as they are. The publish time is when the row was first published, kept when it goes back to draft; null until then.
 * <p>
 * Rows are only ever created as drafts of type post ({@link #draftOf}) or template ({@link #templateOf}) and revised in
 * title, slug and content ({@link #revise}), each save recording its {@link PostSource}.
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

	/** Counts the saves; Hibernate adds 1 with each update and refuses an update of a row another save changed first. */
	@Version
	@ColumnDefault("0")
	@Column(name = "VERSION", nullable = false)
	private Long version;

	@Column(name = "MODIFIED_SOURCE")
	private PostSource modifiedSource;

	@Column(name = "MODIFIED_USER_ID")
	private Long modifiedUserId;

	/** The source of the first image of the content as written there; filled by the post processing, null until then. */
	@Column(name = "THUMBNAIL_URL")
	private String thumbnailUrl;

	/** The first 200 characters of the content as plain text; filled by the post processing, null until then. */
	@Column(name = "POST_SUMMARY")
	private String postSummary;

	protected Post() {
	}

	/** A new draft post. The slug is the stored form; see SlugEncoder. {@code now} is both of its times. */
	public static Post draftOf(long authorId, String title, String slug, String content, String hashTags,
			PostSource source, LocalDateTime now) {
		Post post = new Post();
		post.authorId = authorId;
		post.type = PostType.POST;
		post.status = PostStatus.DRAFT;
		post.createdAt = now;
		post.revise(title, slug, content, hashTags, source, now, authorId);
		return post;
	}

	/** A new draft template, which starts new posts; otherwise like {@link #draftOf}. */
	public static Post templateOf(long authorId, String title, String slug, String content, String hashTags,
			PostSource source, LocalDateTime now) {
		Post template = draftOf(authorId, title, slug, content, hashTags, source, now);
		template.type = PostType.TEMPLATE;
		return template;
	}

	/** Records the author's nick name as it is when the post is saved, null when the author has set none. */
	public void signedAs(String nick) {
		this.authorNick = nick;
	}

	/**
	 * Sets the status, which the service has checked to be one a client may set (see PostStatus#settable). The first move to
	 * {@link PostStatus#PUBLISH} records {@code now} as the publish time; it stays when the row goes back to draft.
	 */
	public void moveTo(PostStatus status, LocalDateTime now) {
		this.status = status;
		if (status == PostStatus.PUBLISH && this.publishedAt == null) {
			this.publishedAt = now;
		}
	}

	/**
	 * Replaces title, slug and content and records the modification time and where the save came from. The status stays as
	 * it is, and so do the hash tags when none are given (null).
	 */
	public void revise(String title, String slug, String content, String hashTags, PostSource source, LocalDateTime now, long savedBy) {
		if (hashTags != null) {
			this.hashTags = hashTags;
		}
		this.title = title;
		this.slug = slug;
		this.content = content;
		this.modifiedAt = now;
		this.modifiedSource = source;
		this.modifiedUserId = savedBy;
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

	/** KST. */
	public LocalDateTime createdAt() {
		return this.createdAt;
	}

	/** KST; null for a row never published. */
	public LocalDateTime publishedAt() {
		return this.publishedAt;
	}

	/** KST. */
	public LocalDateTime modifiedAt() {
		return this.modifiedAt;
	}

	/** The number of saves of the row, 0 for a new one. */
	public Long version() {
		return this.version;
	}

	/** Where the last save came from; null for a row saved before it was recorded. */
	public PostSource modifiedSource() {
		return this.modifiedSource;
	}

	/** The user who made the last save: the MCP key's owner for an MCP save; null before it was recorded. */
	public Long modifiedUserId() {
		return this.modifiedUserId;
	}

	/** The first image as written in the content, relative or absolute; null when it has none or is not processed yet. */
	public String thumbnailUrl() {
		return this.thumbnailUrl;
	}

	/** The summary of the content; null while the row is not processed yet. */
	public String postSummary() {
		return this.postSummary;
	}

}
