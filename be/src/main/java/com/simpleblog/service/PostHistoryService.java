package com.simpleblog.service;

import com.simpleblog.component.PostHistoryStore;
import com.simpleblog.component.SlugEncoder;
import com.simpleblog.dto.PostHistory;
import com.simpleblog.dto.PostHistoryVersion;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.exception.PostNotFoundException;
import com.simpleblog.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The history of a post, page or template for whoever may read the row itself, see {@link PostService#postBody}. Its author sees
 * every version; anyone else only the versions saved as published, so what was written before publishing is not shown.
 */
@Service
public class PostHistoryService {

	private final PostRepository postRepository;

	private final SlugEncoder slugEncoder;

	private final UserService userService;

	private final PostHistoryStore historyStore;

	public PostHistoryService(PostRepository postRepository, SlugEncoder slugEncoder, UserService userService,
			PostHistoryStore historyStore) {
		this.postRepository = postRepository;
		this.slugEncoder = slugEncoder;
		this.userService = userService;
		this.historyStore = historyStore;
	}

	@Transactional(readOnly = true)
	public PostHistory history(String slug) {
		long viewerId = this.userService.currentViewerId();
		Post post = readablePost(slug, viewerId);
		return new PostHistory(this.historyStore.listOfVersions(post.id())
			.stream()
			.filter((entry) -> seenBy(post, viewerId, entry.status()))
			.toList());
	}

	@Transactional(readOnly = true)
	public PostHistoryVersion historyVersion(String slug, long version) {
		long viewerId = this.userService.currentViewerId();
		Post post = readablePost(slug, viewerId);
		return this.historyStore.read(post.id(), version)
			.filter((found) -> seenBy(post, viewerId, found.status()))
			.orElseThrow(() -> new PostNotFoundException(slug));
	}

	/** A published row to anyone; a draft or private one only to its author, to anyone else it is as if it did not exist. */
	private Post readablePost(String slug, long viewerId) {
		return this.postRepository.post(this.slugEncoder.encode(slug))
			.filter((post) -> post.status() == PostStatus.PUBLISH || post.editableBy(viewerId))
			.orElseThrow(() -> new PostNotFoundException(slug));
	}

	private boolean seenBy(Post post, long viewerId, PostStatus savedAs) {
		return post.editableBy(viewerId) || savedAs == PostStatus.PUBLISH;
	}

}
