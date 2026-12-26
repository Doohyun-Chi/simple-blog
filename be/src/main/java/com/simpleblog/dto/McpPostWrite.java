package com.simpleblog.dto;

import java.time.LocalDateTime;

/** What a save decided, in place of the saved post, as be/mcpapispec.yaml's {@code PostWrite}: the client sent the content. */
public record McpPostWrite(String slug, long version, LocalDateTime modified, String hashTags) {

	public static McpPostWrite from(PostBody body) {
		return new McpPostWrite(body.slug(), body.version(), body.modified(), body.hashTags());
	}

}
