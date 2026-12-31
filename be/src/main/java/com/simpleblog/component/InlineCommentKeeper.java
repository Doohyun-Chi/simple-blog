package com.simpleblog.component;

import java.time.LocalDateTime;
import java.util.List;

import com.simpleblog.dto.PostInput;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostInlineComment;
import com.simpleblog.repository.PostInlineCommentRepository;
import org.springframework.stereotype.Component;

/**
 * Keeps the comment links of a body in step with the comments of its post on every save (be/apispec.yaml, updatePost). Only the shown
 * comments count: a comment made before the post was listed is not there, so its link goes and is never restored. A root whose link is
 * lost, and can be restored, is linked again; one that cannot becomes a comment on the whole post. Runs in the transaction of the save.
 */
@Component
public class InlineCommentKeeper {

	private final PostInlineCommentRepository commentRepository;

	private final CommentLinks commentLinks;

	private final InlineCommentAccess access;

	public InlineCommentKeeper(PostInlineCommentRepository commentRepository, CommentLinks commentLinks, InlineCommentAccess access) {
		this.commentRepository = commentRepository;
		this.commentLinks = commentLinks;
		this.access = access;
	}

	/** The input with its content kept in step with the shown comments of the post. */
	public PostInput keep(Post post, PostInput input) {
		if (input.content() == null) {
			return input;
		}
		LocalDateTime since = this.access.shownSince(post);
		List<PostInlineComment> roots = this.commentRepository.listOfCommentsOf(post.id()).stream()
			.filter((comment) -> comment.parentId() == null).toList();
		roots.stream().filter((root) -> !InlineCommentAccess.isShown(root, since) && root.anchorKey() != null)
			.forEach(PostInlineComment::detachAnchor);
		List<PostInlineComment> shown = roots.stream().filter((root) -> InlineCommentAccess.isShown(root, since)).toList();
		CommentAnchors.Kept kept = CommentAnchors.keep(input.content(), shown, this.commentLinks::urlOf);
		shown.stream().filter((root) -> root.anchorKey() != null && !kept.present().contains(root.anchorKey()))
			.forEach(PostInlineComment::detachAnchor);
		return input.withContent(kept.content());
	}

	/**
	 * The body of a post moved without its comments: every comment link is unwrapped to its text, and every root's anchor is detached,
	 * so the comments are no longer reachable from the body (architecture-for-circle, movePost).
	 */
	public String withoutComments(Post post) {
		this.commentRepository.listOfCommentsOf(post.id()).stream()
			.filter((comment) -> comment.parentId() == null && comment.anchorKey() != null)
			.forEach(PostInlineComment::detachAnchor);
		return CommentAnchors.keep(post.content(), List.of(), this.commentLinks::urlOf).content();
	}

}
