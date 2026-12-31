package com.simpleblog.component;

import java.util.List;

import com.simpleblog.config.CacheConfig;
import com.simpleblog.dto.PostListRequest;
import com.simpleblog.dto.PostListView;
import com.simpleblog.dto.PostSummary;
import com.simpleblog.repository.OffsetPage;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.service.UserService;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

/**
 * The rows of the post list, read from the table: one row more than the limit, to tell whether another one follows, with
 * the times in KST and no likes yet. Matching posts are found by a pattern in the title or the content, or by a tag. For the card
 * view each row also has the thumbnail and the excerpt the post processing kept, none while a post is not processed yet.
 */
@Component
public class PostListRows {

	private final PostRepository postRepository;

	private final PostExcerpt excerpt;

	private final LikePattern likePattern;

	private final HashTagTokens tokens;

	public PostListRows(PostRepository postRepository, PostExcerpt excerpt, LikePattern likePattern, HashTagTokens tokens) {
		this.postRepository = postRepository;
		this.excerpt = excerpt;
		this.likePattern = likePattern;
		this.tokens = tokens;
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
		Pageable page = pageOf(request);
		if (request.view() == PostListView.CARD) {
			return withAbsoluteThumbnails(this.postRepository.listOfPostCardsContaining(pattern, viewerId, mine, page), request.origin());
		}
		return this.postRepository.listOfPostsContaining(pattern, viewerId, mine, page);
	}

	/** The rows of the posts that carry the tag (any case) the same way {@link #listOfRows} lists the posts that match a pattern. */
	public List<PostSummary> listOfTaggedRows(String tag, long viewerId, PostListRequest request) {
		boolean mine = request.scope().mine();
		if (mine && viewerId == UserService.ANONYMOUS) {
			return List.of();
		}
		String tagKey = this.tokens.keyOf(tag);
		Pageable page = pageOf(request);
		if (request.view() == PostListView.CARD) {
			return withAbsoluteThumbnails(this.postRepository.listOfPostCardsTagged(tagKey, viewerId, mine, page), request.origin());
		}
		return this.postRepository.listOfPostsTagged(tagKey, viewerId, mine, page);
	}

	private Pageable pageOf(PostListRequest request) {
		return new OffsetPage(request.offset(), request.limit() == null ? Integer.MAX_VALUE : request.limit() + 1);
	}

	/** The cards with the thumbnail made absolute against the origin of this server, as the card view shows them. */
	public List<PostSummary> withAbsoluteThumbnails(List<PostSummary> cards, String origin) {
		return cards.stream().map((card) -> card.withThumbnail(this.excerpt.absoluteOf(card.thumbnail(), origin))).toList();
	}

}
