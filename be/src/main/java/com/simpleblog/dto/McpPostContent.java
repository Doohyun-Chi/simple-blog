package com.simpleblog.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.simpleblog.entity.PostStatus;
import com.simpleblog.entity.PostType;

/**
 * A post with its content as in be/mcpapispec.yaml ({@code PostContent}), and the simplified sources of the diagrams its
 * content shows.
 */
public record McpPostContent(String slug, String title, String content, PostStatus status, PostType type, LocalDateTime date,
		LocalDateTime published, LocalDateTime modified, String hashTags, long version, List<PostDiagram> diagrams) {

	public static McpPostContent from(PostBody body, List<PostDiagram> diagrams) {
		return new McpPostContent(body.slug(), body.title(), body.content(), body.status(), body.type(), body.date(), body.published(), body.modified(),
				body.hashTags(), body.version(), diagrams);
	}

}
