package com.simpleblog.component;

import java.util.List;

import com.simpleblog.dto.PostInput;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostInlineComment;
import com.simpleblog.repository.PostInlineCommentRepository;
import org.springframework.stereotype.Component;

/**
 * Keeps the comment links of a body in step with the comments of its post on every save (be/apispec.yaml, updatePost). A root whose
 * link is lost, and cannot be restored, becomes a comment on the whole post. Runs in the transaction of the save.
 */
@Component
public class InlineCommentKeeper {

	private final PostInlineCommentRepository commentRepository;

	private final CommentLinks commentLinks;

	public InlineCommentKeeper(PostInlineCommentRepository commentRepository, CommentLinks commentLinks) {
		this.commentRepository = commentRepository;
		this.commentLinks = commentLinks;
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

	/** The input with its content kept in step with the comments of the post. */
	public PostInput keep(Post post, PostInput input) {
		if (input.content() == null) {
			return input;
		}
		List<PostInlineComment> roots = this.commentRepository.listOfCommentsOf(post.id()).stream().filter((comment) -> comment.parentId() == null)
				.toList();
		CommentAnchors.Kept kept = CommentAnchors.keep(input.content(), roots, this.commentLinks::urlOf);
		roots.stream().filter((root) -> root.anchorKey() != null && !kept.present().contains(root.anchorKey()))
				.forEach(PostInlineComment::detachAnchor);
		return input.withContent(kept.content());
	}

}
