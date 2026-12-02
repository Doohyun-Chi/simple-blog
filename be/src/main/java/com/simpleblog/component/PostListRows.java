package com.simpleblog.component;

import java.util.List;

import com.simpleblog.config.CacheConfig;
import com.simpleblog.dto.PostListRequest;
import com.simpleblog.dto.PostListView;
import com.simpleblog.dto.PostSummary;
import com.simpleblog.entity.Post;
import com.simpleblog.repository.OffsetPage;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.service.UserService;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

/**
 * The rows of the post list, read from the table: one row more than the limit, to tell whether another one follows, with
 * the times in KST and no likes yet. For the card view each row also has a thumbnail and an excerpt.
 */
@Component
public class PostListRows {

	private final PostRepository postRepository;

	private final PostExcerpt excerpt;

	private final LikePattern likePattern;

	public PostListRows(PostRepository postRepository, PostExcerpt excerpt, LikePattern likePattern) {
		this.postRepository = postRepository;
		this.excerpt = excerpt;
		this.likePattern = likePattern;
	}

	/**
	 * The rows an anonymous visitor gets without a query: the published posts only, the same for everyone. They are cached until a post
	 * is created, changed or deleted ({@link CacheRefresh}); a search is never cached.
	 */
	@Cacheable(cacheNames = CacheConfig.POST_LIST_CACHE, key = "{#request.view(), #request.limit(), #request.offset(), #request.origin()}")
	public List<PostSummary> listOfPublishedRows(PostListRequest request) {
		return List.copyOf(listOfRows(this.likePattern.containing(""), UserService.ANONYMOUS, request));
	}

	/** The rows matching the pattern: the published posts plus every post of the viewer, or with the scope mine the viewer's only. */
	public List<PostSummary> listOfRows(String pattern, long viewerId, PostListRequest request) {
		boolean mine = request.scope().mine();
		if (mine && viewerId == UserService.ANONYMOUS) {
			return List.of();
		}
		Pageable page = new OffsetPage(request.offset(), request.limit() == null ? Integer.MAX_VALUE : request.limit() + 1);
		if (request.view() == PostListView.CARD) {
			return this.postRepository.listOfPostCardsContaining(pattern, viewerId, mine, page)
				.stream()
				.map((post) -> cardOf(post, request.origin()))
				.toList();
		}
		return this.postRepository.listOfPostsContaining(pattern, viewerId, mine, page);
	}

	/** The card of a post: its summary with the thumbnail and the excerpt, and no likes. */
	public PostSummary cardOf(Post post, String origin) {
		return new PostSummary(post.id(), post.title(), post.slug(), post.status(), post.createdAt(), post.publishedAt(),
				post.authorNick(), 0, false, this.excerpt.firstImageOf(post.content(), origin).orElse(null),
				this.excerpt.descriptionOf(post.content()));
	}

}
