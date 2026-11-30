package com.simpleblog.service;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.simpleblog.component.LikePattern;
import com.simpleblog.component.PostExcerpt;
import com.simpleblog.dto.PostList;
import com.simpleblog.dto.PostListRequest;
import com.simpleblog.dto.PostListView;
import com.simpleblog.dto.PostQueryType;
import com.simpleblog.dto.PostSummary;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostSocialStat;
import com.simpleblog.exception.InvalidPostQueryException;
import com.simpleblog.exception.UnsupportedPostQueryTypeException;
import com.simpleblog.repository.OffsetPage;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.repository.PostSocialRepository;
import com.simpleblog.repository.PostSocialStatRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The post list of be/apispec.yaml: search, paging and, for the card view, a thumbnail and an excerpt of each post. */
@Service
public class PostListService {

	private static final int MIN_LIMIT = 1;

	private static final int MAX_LIMIT = 100;

	private final PostRepository postRepository;

	private final PostSocialStatRepository statRepository;

	private final PostSocialRepository socialRepository;

	private final LikePattern likePattern;

	private final PostExcerpt excerpt;

	private final Clock clock;

	public PostListService(PostRepository postRepository, PostSocialStatRepository statRepository,
			PostSocialRepository socialRepository, LikePattern likePattern, PostExcerpt excerpt, Clock clock) {
		this.postRepository = postRepository;
		this.statRepository = statRepository;
		this.socialRepository = socialRepository;
		this.likePattern = likePattern;
		this.excerpt = excerpt;
		this.clock = clock;
	}

	/**
	 * The published posts plus every post of the viewer whatever its status, or with the scope mine the viewer's posts only, newest
	 * first, from the {@code offset}th on. Without a query every one of them matches. Without a limit every match is returned and there is no next one.
	 */
	@Transactional(readOnly = true)
	public PostList listOfPosts(long viewerId, PostListRequest request) {
		validate(request);
		String pattern = this.likePattern.containing(request.query() == null ? "" : request.query());
		List<PostSummary> rows = rowsOf(pattern, viewerId, request).stream().map((summary) -> summary.inZone(this.clock.getZone())).toList();
		boolean hasNext = request.limit() != null && rows.size() > request.limit();
		return new PostList(withLikes(hasNext ? rows.subList(0, request.limit()) : rows, viewerId), hasNext);
	}

	/**
	 * The summaries with the number of likes of each post (0 for a post never liked) and whether the viewer likes it, read in
	 * one query each; an anonymous visitor likes none.
	 */
	private List<PostSummary> withLikes(List<PostSummary> summaries, long viewerId) {
		if (summaries.isEmpty()) {
			return summaries;
		}
		List<Long> ids = summaries.stream().map(PostSummary::id).toList();
		Map<Long, Integer> likes = this.statRepository.findAllByPostIdIn(ids)
			.stream()
			.collect(Collectors.toMap(PostSocialStat::postId, PostSocialStat::socialCount));
		Set<Long> liked = viewerId == UserService.ANONYMOUS ? Set.of() : Set.copyOf(this.socialRepository.listOfLikedPostIds(viewerId, ids));
		return summaries.stream()
			.map((summary) -> summary.withLikes(likes.getOrDefault(summary.id(), 0), liked.contains(summary.id())))
			.toList();
	}

	private void validate(PostListRequest request) {
		if (request.query() != null && request.query().isBlank()) {
			throw new InvalidPostQueryException("query must contain at least one non-whitespace character");
		}
		if (request.queryType() != PostQueryType.KEYWORD) {
			throw new UnsupportedPostQueryTypeException(request.queryType());
		}
		if (request.limit() != null && (request.limit() < MIN_LIMIT || request.limit() > MAX_LIMIT)) {
			throw new InvalidPostQueryException("limit must be from " + MIN_LIMIT + " to " + MAX_LIMIT);
		}
		if (request.offset() < 0) {
			throw new InvalidPostQueryException("offset must not be negative");
		}
	}

	/** One row more than the limit, to tell whether another one follows. A visitor who is not signed in has no posts of their own. */
	private List<PostSummary> rowsOf(String pattern, long viewerId, PostListRequest request) {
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

	private PostSummary cardOf(Post post, String origin) {
		return new PostSummary(post.id(), post.title(), post.slug(), post.status(), post.createdAt(), post.publishedAt(),
				post.authorNick(), 0, false, this.excerpt.firstImageOf(post.content(), origin).orElse(null),
				this.excerpt.descriptionOf(post.content()));
	}

}
