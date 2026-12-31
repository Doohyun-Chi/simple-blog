package com.simpleblog.component;

import java.time.Clock;
import java.util.ArrayList;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.simpleblog.component.CircleAccess.Membership;
import com.simpleblog.entity.CirclePost;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostType;
import com.simpleblog.exception.InvalidPostException;
import com.simpleblog.exception.NotPostAuthorException;
import com.simpleblog.exception.PostNotFoundException;
import com.simpleblog.repository.CircleRepository;
import com.simpleblog.repository.CirclePostRepository;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.service.UserService;
import org.springframework.stereotype.Component;

/**
 * The part of moving and copying a post that both share (architecture-for-circle, movePost and createPostCopy): the author's own post,
 * the locks of the circles it is listed in, the rule of comments that need a circle, and the time of a change.
 */
@Component
public class CirclePostOwnership {

	private final PostRepository postRepository;

	private final CircleRepository circleRepository;

	private final CirclePostRepository linkRepository;

	private final SlugEncoder slugEncoder;

	private final CirclePostViewers circlePostViewers;

	private final CircleAccess access;

	private final Clock clock;

	public CirclePostOwnership(PostRepository postRepository, CircleRepository circleRepository, CirclePostRepository linkRepository,
			SlugEncoder slugEncoder, CirclePostViewers circlePostViewers, CircleAccess access, Clock clock) {
		this.postRepository = postRepository;
		this.circleRepository = circleRepository;
		this.linkRepository = linkRepository;
		this.slugEncoder = slugEncoder;
		this.circlePostViewers = circlePostViewers;
		this.access = access;
		this.clock = clock;
	}

	/** A post the requester may read, of the type post; another author's is 403, and a draft of another author is not found. */
	public Post authorOf(String slug, long userId) {
		Post post = this.postRepository.post(this.slugEncoder.encode(slug))
			.filter((found) -> found.type() == PostType.POST && this.circlePostViewers.readableBy(found, userId))
			.orElseThrow(() -> new PostNotFoundException(slug));
		if (!post.editableBy(userId)) {
			throw new NotPostAuthorException(slug);
		}
		return post;
	}

	/**
	 * The requester's membership of the target circle, read after the target and the circles the post is listed in are locked, in
	 * ascending id order: the project's lock order, so two moves in opposite directions do not wait on each other. A missing target is 404.
	 */
	public Membership lockedTargetOf(String circleSlug, Post post, long userId) {
		List<Long> ids = new ArrayList<>(this.linkRepository.listOfCircleIdsOf(post.id()));
		this.circleRepository.findBySlug(circleSlug).ifPresent((target) -> ids.add(target.id()));
		ids.stream().distinct().sorted().forEach(this.circleRepository::lockedById);
		return this.access.lockedMembershipOf(circleSlug, userId);
	}

	/** Comments can only go with a post that is listed in a circle. */
	public static void requireCommentsFit(Boolean includeComments, List<CirclePost> links) {
		if (Boolean.TRUE.equals(includeComments) && links.isEmpty()) {
			throw new InvalidPostException("includeComments is true for a post in no circle");
		}
	}

	/** Now in KST, in whole seconds like the spec's date format. */
	public LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
