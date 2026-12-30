package com.simpleblog.component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.simpleblog.dto.PostSummary;
import com.simpleblog.entity.PostSocialStat;
import com.simpleblog.repository.PostSocialRepository;
import com.simpleblog.repository.PostSocialStatRepository;
import com.simpleblog.service.UserService;
import org.springframework.stereotype.Component;

/** The likes of the posts in a list: the number of likes of each post and whether the viewer likes it. */
@Component
public class PostLikes {

	private final PostSocialStatRepository statRepository;

	private final PostSocialRepository socialRepository;

	public PostLikes(PostSocialStatRepository statRepository, PostSocialRepository socialRepository) {
		this.statRepository = statRepository;
		this.socialRepository = socialRepository;
	}

	/**
	 * The summaries with the number of likes of each post (0 for a post never liked) and whether the viewer likes it, read in
	 * one query each; an anonymous visitor likes none.
	 */
	public List<PostSummary> withLikes(List<PostSummary> summaries, long viewerId) {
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

}
