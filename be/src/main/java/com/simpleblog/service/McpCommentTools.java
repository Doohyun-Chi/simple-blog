package com.simpleblog.service;

import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

import com.simpleblog.component.CommentAnchors;
import com.simpleblog.dto.Comment;
import com.simpleblog.dto.CommentReplyInput;
import com.simpleblog.dto.CommentThread;
import com.simpleblog.dto.CommentThreadList;
import com.simpleblog.dto.PostBody;
import com.simpleblog.entity.AuthorKind;
import com.simpleblog.exception.CircleForbiddenException;
import com.simpleblog.exception.McpToolException;
import com.simpleblog.exception.PostNotFoundException;
import org.springframework.stereotype.Service;

/**
 * The comment tools of the MCP server (be/mcpapispec.yaml): list_post_comments and reply_post_comment. They run as the user of the
 * key, with the rights of the web: a post the user cannot see is as if it did not exist, and a visible post whose comments the user
 * may not read or write is refused the same way for every reason.
 */
@Service
public class McpCommentTools {

	/** The answer for a post whose comments the key's user may not read or write, whatever the reason (be/mcpapispec.yaml). */
	static final String NO_RIGHT = "The key's user has no comment right on this post.";

	private final PostService postService;

	private final InlineCommentService commentService;

	public McpCommentTools(PostService postService, InlineCommentService commentService) {
		this.postService = postService;
		this.commentService = commentService;
	}

	/** The threads of the post in the order of their comment links in the body; a thread without a link comes last. */
	public CommentThreadList listComments(String slug, Boolean resolved) {
		PostBody body = visible(slug);
		CommentThreadList threads = withRight(() -> this.commentService.threadsOf(slug, resolved));
		return new CommentThreadList(inBodyOrder(threads.threads(), body.content()));
	}

	/** A reply to a root comment, saved with the key's user as its author and the kind AGENT. */
	public Comment reply(String slug, long commentId, String comment) {
		visible(slug);
		return withRight(() -> this.commentService.reply(slug, commentId, new CommentReplyInput(comment), AuthorKind.AGENT));
	}

	/** The post when the key's user may see it; otherwise it is as if it did not exist, with the text the spec gives. */
	private PostBody visible(String slug) {
		try {
			return this.postService.postBody(slug);
		}
		catch (PostNotFoundException ex) {
			throw new McpToolException("No post or page has the slug: " + slug);
		}
	}

	private <T> T withRight(Supplier<T> action) {
		try {
			return action.get();
		}
		catch (CircleForbiddenException | PostNotFoundException ex) {
			throw new McpToolException(NO_RIGHT);
		}
	}

	private static List<CommentThread> inBodyOrder(List<CommentThread> threads, String content) {
		List<String> keys = CommentAnchors.keysInOrder(content);
		return threads.stream().sorted(Comparator.comparingInt((CommentThread thread) -> positionOf(thread, keys))).toList();
	}

	private static int positionOf(CommentThread thread, List<String> keys) {
		int index = keys.indexOf(keyOf(thread.comment().anchorUrl()));
		return index == -1 ? keys.size() : index;
	}

	/** The key of a comment link, its last part: the link is the frontend origin with {@code /comment/{key}}. */
	private static String keyOf(String anchorUrl) {
		return anchorUrl == null ? "" : anchorUrl.substring(anchorUrl.lastIndexOf('/') + 1);
	}

}
