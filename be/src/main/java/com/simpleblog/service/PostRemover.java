package com.simpleblog.service;

import com.simpleblog.component.CacheRefresh;
import com.simpleblog.component.PostIntegrations;
import com.simpleblog.dto.PostDeleted;
import com.simpleblog.entity.Post;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.repository.PostTemplateRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Everything that goes when a post goes: its bookmarks, its social data, its integrations, its row in the template list, the post
 * itself, and the caches that show it. Called by {@link PostService}, which keeps the transaction and the ownership check.
 */
@Component
public class PostRemover {

	private final PostRepository postRepository;

	private final PostTemplateRepository templateRepository;

	private final BookmarkService bookmarkService;

	private final PostSocialService socialService;

	private final PostIntegrations integrations;

	private final ApplicationEventPublisher events;

	private final CacheRefresh cacheRefresh;

	public PostRemover(PostRepository postRepository, PostTemplateRepository templateRepository, BookmarkService bookmarkService,
			PostSocialService socialService, PostIntegrations integrations, ApplicationEventPublisher events, CacheRefresh cacheRefresh) {
		this.postRepository = postRepository;
		this.templateRepository = templateRepository;
		this.bookmarkService = bookmarkService;
		this.socialService = socialService;
		this.integrations = integrations;
		this.events = events;
		this.cacheRefresh = cacheRefresh;
	}

	/** Removes the post and what belongs to it, in this order; PostDeleted goes out before the row is deleted. */
	void remove(Post post) {
		this.bookmarkService.removeOfPost(post.id());
		this.socialService.removeOfPost(post.id());
		this.integrations.remove(post.id());
		this.templateRepository.findById(post.id()).ifPresent(this.templateRepository::delete);
		this.events.publishEvent(new PostDeleted(post.id()));
		this.postRepository.delete(post);
		this.cacheRefresh.afterPostChange();
	}

}
