package com.simpleblog.component;

import java.util.List;
import java.util.Set;

import com.simpleblog.dto.PostSummary;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.service.UserService;
import org.springframework.stereotype.Component;

/** Marks the summaries of a list the requester wrote (canEdit), in one query per list; an anonymous visitor wrote none. */
@Component
public class PostAuthorship {

	private final PostRepository postRepository;

	public PostAuthorship(PostRepository postRepository) {
		this.postRepository = postRepository;
	}

	public List<PostSummary> withCanEdit(List<PostSummary> summaries, long viewerId) {
		if (summaries.isEmpty() || viewerId == UserService.ANONYMOUS) {
			return summaries;
		}
		List<Long> ids = summaries.stream().map(PostSummary::id).toList();
		Set<Long> written = Set.copyOf(this.postRepository.listOfIdsAuthoredBy(ids, viewerId));
		return summaries.stream().map((summary) -> summary.withCanEdit(written.contains(summary.id()))).toList();
	}

}
