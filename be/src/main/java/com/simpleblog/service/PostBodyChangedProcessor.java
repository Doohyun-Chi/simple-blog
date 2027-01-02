package com.simpleblog.service;

import com.simpleblog.component.NotificationMessages;
import com.simpleblog.dto.ChangeEvent.PostBodyChanged;
import com.simpleblog.entity.Post;
import com.simpleblog.repository.PostRepository;
import org.springframework.stereotype.Service;

/**
 * Processes a change of a post's content: the author is told, the change waits to be merged with the others of the same actor
 * (architecture-for-notification, Event Generation). A post deleted meanwhile is skipped.
 */
@Service
public class PostBodyChangedProcessor implements ChangeProcessor<PostBodyChanged> {

	private final PostRepository posts;

	private final NotificationWriter writer;

	private final NotificationMessages messages;

	public PostBodyChangedProcessor(PostRepository posts, NotificationWriter writer, NotificationMessages messages) {
		this.posts = posts;
		this.writer = writer;
		this.messages = messages;
	}

	@Override
	public Class<PostBodyChanged> eventType() {
		return PostBodyChanged.class;
	}

	@Override
	public void process(PostBodyChanged event) {
		Post post = this.posts.findById(event.postId()).orElse(null);
		if (post == null || post.authorId() == null || event.actor().isPersonOf(post.authorId())) {
			return;
		}
		this.writer.waitForMerge(post.authorId(), post.id(), event.actor(), this.messages.bodyChanged(event.actor(), post));
	}

}
