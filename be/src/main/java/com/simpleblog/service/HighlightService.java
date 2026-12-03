package com.simpleblog.service;

import com.simpleblog.component.PostListRows;
import com.simpleblog.config.CacheConfig;
import com.simpleblog.dto.HighlightList;
import com.simpleblog.dto.HighlightRow;
import com.simpleblog.dto.PostHighlight;
import com.simpleblog.exception.InvalidHighlightLimitException;
import com.simpleblog.repository.OffsetPage;
import com.simpleblog.repository.PostRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The published posts readers like most, the same for every requester. The answer of each limit is cached for a while
 * ({@link CacheConfig#HIGHLIGHT_CACHE}); a like does not renew it, a post that is created, changed or deleted does.
 */
@Service
public class HighlightService {

	public static final int MIN_LIMIT = 1;

	private final PostRepository postRepository;

	private final PostListRows rows;

	/** The default and the largest limit, {@code simpleblog.highlight.limit}. */
	private final int maxLimit;

	public HighlightService(PostRepository postRepository, PostListRows rows,
			@Value("${simpleblog.highlight.limit:30}") int maxLimit) {
		this.postRepository = postRepository;
		this.rows = rows;
		this.maxLimit = maxLimit;
	}

	/** The limit to answer with: the requested one, or the configured largest one when the request has none. */
	public int limitOf(Integer requested) {
		return requested == null ? this.maxLimit : requested;
	}

	/** The {@code limit} most liked published posts; {@code origin} completes a relative image source, so each origin has its own cached answer. */
	@Cacheable(cacheNames = CacheConfig.HIGHLIGHT_CACHE, key = "{#limit, #origin}")
	@Transactional(readOnly = true)
	public HighlightList listOfHighlights(int limit, String origin) {
		if (limit < MIN_LIMIT || limit > this.maxLimit) {
			throw new InvalidHighlightLimitException("limit must be from " + MIN_LIMIT + " to " + this.maxLimit);
		}
		return new HighlightList(this.postRepository.listOfHighlightRows(new OffsetPage(0, limit))
			.stream()
			.map((row) -> highlightOf(row, origin))
			.toList());
	}

	private PostHighlight highlightOf(HighlightRow row, String origin) {
		return PostHighlight.of(this.rows.cardOf(row.post(), origin), row.likes());
	}

}
