package com.simpleblog.dto;

import java.time.LocalDateTime;
import java.util.Objects;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.simpleblog.entity.IntegrationType;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostSource;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.entity.PostType;

/**
 * A post's body as in be/apispec.yaml. {@code slug} is the stored form (percent-encoded for non-ASCII).
 * {@code date}, {@code published} and {@code modified} are the site's local time (KST) with no offset ({@code published} null for a
 * post never published), like the WordPress REST API's fields
 * of the same names; the table keeps them in the same zone. {@code hashTags} is the comma separated stored text, empty when there is none. {@code canEdit} tells whether the requester may update and delete it. {@code author} is the nick name kept with the post and {@code bookmarkId} the requester's bookmark of it; both may be null. {@code version} counts the saves and {@code modifiedSource} is where the last one came from (null before it was recorded).
 */
public record PostBody(long id, String title, String slug, String content, PostStatus status, PostType type, LocalDateTime date,
		LocalDateTime published, LocalDateTime modified, String hashTags, boolean canEdit, boolean canEditBody, boolean canManage,
		String author, Long bookmarkId, long version, PostSource modifiedSource,
		@JsonInclude(JsonInclude.Include.NON_NULL) Boolean allowCoedit, @JsonInclude(JsonInclude.Include.NON_NULL) String circleSlug,
		@JsonInclude(JsonInclude.Include.NON_NULL) List<IntegrationType> integrations) {

	/** {@code canEditBody} and {@code canManage} are the requester's rights over the post (see PostAccess). */
	/** {@code allowCoedit} and {@code circleSlug} come from the post's only circle link; null (absent) unless it is linked to exactly one circle. */
	/** {@code integrations} is null (absent) unless the requester may update the body. */
	public static PostBody from(Post post, long viewerId, PostRights rights, SoleCircle sole, Long bookmarkId,
			List<IntegrationType> integrations) {
		return new PostBody(post.id(), post.title(), post.slug(), post.content(), post.status(), post.type(), post.createdAt(),
				post.publishedAt(), post.modifiedAt(), Objects.requireNonNullElse(post.hashTags(), ""),
				post.editableBy(viewerId), rights.canEditBody(), rights.canManage(), post.authorNick(), bookmarkId, post.version(),
				post.modifiedSource(), sole == null ? null : sole.allowCoedit(), sole == null ? null : sole.slug(), integrations);
	}

}
