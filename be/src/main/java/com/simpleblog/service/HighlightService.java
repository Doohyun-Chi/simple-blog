package com.simpleblog.service;

import com.simpleblog.component.PostListRows;
import com.simpleblog.config.CacheConfig;
import com.simpleblog.dto.HighlightList;
import com.simpleblog.dto.HighlightRow;
import com.simpleblog.dto.PostHighlight;
import com.simpleblog.exception.InvalidHighlightLimitException;
import com.simpleblog.repository.OffsetPage;
import com.simpleblog.repository.PostRepository;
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

	public static final int MAX_LIMIT = 30;

	private final PostRepository postRepository;

	private final PostListRows rows;

	public HighlightService(PostRepository postRepository, PostListRows rows) {
		this.postRepository = postRepository;
		this.rows = rows;
	}

	/** The {@code limit} most liked published posts; {@code origin} completes a relative image source, so each origin has its own cached answer. */
	@Cacheable(cacheNames = CacheConfig.HIGHLIGHT_CACHE, key = "{#limit, #origin}")
	@Transactional(readOnly = true)
	public HighlightList listOfHighlights(int limit, String origin) {
		if (limit < MIN_LIMIT || limit > MAX_LIMIT) {
			throw new InvalidHighlightLimitException("limit must be from " + MIN_LIMIT + " to " + MAX_LIMIT);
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
