package com.simpleblog.service;

import java.util.List;

import com.simpleblog.component.CircleAccess;
import com.simpleblog.component.CircleAccess.Membership;
import com.simpleblog.component.PostAuthorship;
import com.simpleblog.component.PostLikes;
import com.simpleblog.component.PostListRows;
import com.simpleblog.dto.CircleHighlightList;
import com.simpleblog.dto.PostSummary;
import com.simpleblog.exception.InvalidHighlightLimitException;
import com.simpleblog.repository.CirclePostRepository;
import com.simpleblog.repository.OffsetPage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The posts of a circle that readers like most, for a member who holds VIEW. The answer differs per requester (the likes of
 * each), so it is never cached.
 */
@Service
public class CircleHighlightService {

	private static final int MIN_LIMIT = 1;

	private final CircleAccess access;

	private final CirclePostRepository linkRepository;

	private final PostListRows postRows;

	private final PostLikes likes;

	private final PostAuthorship authorship;

	/** The default and the largest limit, shared with the highlights of the front page: {@code simpleblog.highlight.limit}. */
	private final int maxLimit;

	public CircleHighlightService(CircleAccess access, CirclePostRepository linkRepository, PostListRows postRows, PostLikes likes,
			PostAuthorship authorship, @Value("${simpleblog.highlight.limit:30}") int maxLimit) {
		this.access = access;
		this.linkRepository = linkRepository;
		this.postRows = postRows;
		this.likes = likes;
		this.authorship = authorship;
		this.maxLimit = maxLimit;
	}

	/** The {@code limit} most liked posts of the circle that have a like, with the requester's likes; {@code origin} completes a thumbnail. */
	@Transactional(readOnly = true)
	public CircleHighlightList listOfCircleHighlights(String slug, long userId, Integer limit, String origin) {
		validate(limit);
		Membership membership = this.access.membershipOf(slug, userId);
		List<PostSummary> cards = this.linkRepository.listOfCircleHighlightCards(membership.circle().id(), pageOf(limit));
		List<PostSummary> rows = this.postRows.withAbsoluteThumbnails(cards, origin);
		return new CircleHighlightList(this.authorship.withCanEdit(this.likes.withLikes(rows, userId), userId));
	}

	private void validate(Integer limit) {
		if (limit != null && (limit < MIN_LIMIT || limit > this.maxLimit)) {
			throw new InvalidHighlightLimitException("limit must be from " + MIN_LIMIT + " to " + this.maxLimit);
		}
	}

	private OffsetPage pageOf(Integer limit) {
		return new OffsetPage(0, limit == null ? this.maxLimit : limit);
	}

}
