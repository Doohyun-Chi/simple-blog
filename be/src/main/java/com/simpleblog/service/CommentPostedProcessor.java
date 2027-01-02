package com.simpleblog.service;

import java.util.LinkedHashSet;
import java.util.Set;

import com.simpleblog.component.CirclePostViewers;
import com.simpleblog.component.NotificationMessages;
import com.simpleblog.dto.ChangeActor;
import com.simpleblog.dto.ChangeEvent.CommentPosted;
import com.simpleblog.entity.NotificationTitle;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostInlineComment;
import com.simpleblog.repository.PostInlineCommentRepository;
import com.simpleblog.repository.PostRepository;
import org.springframework.stereotype.Service;

/**
 * Processes a comment: the post's author is told of a comment, and of a reply also the author of the comment it answers. A person
 * is not told of their own; a recipient who can no longer read the post is not told either (architecture-for-notification).
 */
@Service
public class CommentPostedProcessor implements ChangeProcessor<CommentPosted> {

	private final PostRepository posts;

	private final PostInlineCommentRepository comments;

	private final CirclePostViewers viewers;

	private final NotificationWriter writer;

	private final NotificationMessages messages;

	public CommentPostedProcessor(PostRepository posts, PostInlineCommentRepository comments, CirclePostViewers viewers,
			NotificationWriter writer, NotificationMessages messages) {
		this.posts = posts;
		this.comments = comments;
		this.viewers = viewers;
		this.writer = writer;
		this.messages = messages;
	}

	@Override
	public Class<CommentPosted> eventType() {
		return CommentPosted.class;
	}

	@Override
	public void process(CommentPosted event) {
		Post post = this.posts.findById(event.postId()).orElse(null);
		PostInlineComment comment = this.comments.findById(event.commentId()).orElse(null);
		if (post == null || comment == null) {
			return;
		}
		boolean reply = comment.parentId() != null;
		for (long recipient : recipientsOf(post, comment)) {
			if (!event.actor().isPersonOf(recipient) && this.viewers.readableBy(post, recipient)) {
				tell(recipient, post, event.actor(), reply);
			}
		}
	}

	/** The author of the post, and for a reply the author of the comment it answers; each user once. */
	private Set<Long> recipientsOf(Post post, PostInlineComment comment) {
		Set<Long> recipients = new LinkedHashSet<>();
		if (comment.parentId() != null) {
			this.comments.findById(comment.parentId()).ifPresent((parent) -> recipients.add(parent.authorId()));
		}
		if (post.authorId() != null) {
			recipients.add(post.authorId());
		}
		return recipients;
	}

	private void tell(long recipient, Post post, ChangeActor actor, boolean reply) {
		if (reply) {
			this.writer.publish(recipient, post.id(), actor, NotificationTitle.REPLY_ADDED, this.messages.replyAdded(actor, post));
		}
		else {
			this.writer.publish(recipient, post.id(), actor, NotificationTitle.COMMENT_ADDED, this.messages.commentAdded(actor, post));
		}
	}

}
