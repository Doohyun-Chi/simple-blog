package com.simpleblog.service;

import java.util.List;

import com.simpleblog.component.LikePattern;
import com.simpleblog.component.PostAuthorship;
import com.simpleblog.component.PostLikes;
import com.simpleblog.component.PostListRows;
import com.simpleblog.dto.PostList;
import com.simpleblog.dto.PostListRequest;
import com.simpleblog.dto.PostQueryType;
import com.simpleblog.dto.PostSummary;
import com.simpleblog.exception.InvalidPostQueryException;
import com.simpleblog.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The post list of be/apispec.yaml: search, paging and, for the card view, a thumbnail and an excerpt of each post. */
@Service
public class PostListService {

	private static final int MIN_LIMIT = 1;

	private static final int MAX_LIMIT = 100;

	private final PostRepository postRepository;

	private final LikePattern likePattern;

	private final PostListRows rows;

	private final PostAuthorship authorship;

	private final PostLikes likes;

	public PostListService(PostRepository postRepository, LikePattern likePattern, PostListRows rows, PostLikes likes, PostAuthorship authorship) {
		this.postRepository = postRepository;
		this.likePattern = likePattern;
		this.rows = rows;
		this.likes = likes;
		this.authorship = authorship;
	}

	/**
	 * The published posts plus every post of the viewer whatever its status, or with the scope mine the viewer's posts only, newest
	 * first, from the {@code offset}th on. Without a query every one of them matches. Without a limit every match is returned and there is no next one.
	 */
	@Transactional(readOnly = true)
	public PostList listOfPosts(long viewerId, PostListRequest request) {
		validate(request);
		String pattern = this.likePattern.containing(request.query() == null ? "" : request.query());
		List<PostSummary> rows = rowsOf(pattern, viewerId, request);
		boolean hasNext = request.limit() != null && rows.size() > request.limit();
		List<PostSummary> page = hasNext ? rows.subList(0, request.limit()) : rows;
		return new PostList(this.authorship.withCanEdit(this.likes.withLikes(page, viewerId), viewerId), hasNext);
	}

	private void validate(PostListRequest request) {
		if (request.query() != null && request.query().isBlank()) {
			throw new InvalidPostQueryException("query must contain at least one non-whitespace character");
		}
		if (request.limit() != null && (request.limit() < MIN_LIMIT || request.limit() > MAX_LIMIT)) {
			throw new InvalidPostQueryException("limit must be from " + MIN_LIMIT + " to " + MAX_LIMIT);
		}
		if (request.offset() < 0) {
			throw new InvalidPostQueryException("offset must not be negative");
		}
	}

	/**
	 * The rows of the list; those everyone sees alike, an anonymous visitor's without a query, come from the cache. A tag query reads
	 * the posts of the tag; without a query the type makes no difference.
	 */
	private List<PostSummary> rowsOf(String pattern, long viewerId, PostListRequest request) {
		if (viewerId == UserService.ANONYMOUS && request.query() == null && !request.scope().mine()) {
			return this.rows.listOfPublishedRows(request);
		}
		if (request.queryType() == PostQueryType.TAG && request.query() != null) {
			return this.rows.listOfTaggedRows(request.query(), viewerId, request);
		}
		return this.rows.listOfRows(pattern, viewerId, request);
	}

}
