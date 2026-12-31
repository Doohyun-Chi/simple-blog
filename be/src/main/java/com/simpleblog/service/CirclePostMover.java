package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.simpleblog.component.CacheRefresh;
import com.simpleblog.component.CircleAccess;
import com.simpleblog.component.CircleAccess.Membership;
import com.simpleblog.component.CirclePostViewers;
import com.simpleblog.component.InlineCommentKeeper;
import com.simpleblog.component.PostAccess;
import com.simpleblog.component.SlugEncoder;
import com.simpleblog.dto.AuditEvent;
import com.simpleblog.dto.PostBody;
import com.simpleblog.dto.PostConflict;
import com.simpleblog.dto.PostMoveInput;
import com.simpleblog.dto.PostSaved;
import com.simpleblog.entity.AuditAction;
import com.simpleblog.entity.CirclePermission;
import com.simpleblog.entity.CirclePost;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostSource;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.entity.PostType;
import com.simpleblog.exception.InvalidPostException;
import com.simpleblog.exception.LinkedPostStatusException;
import com.simpleblog.exception.NotPostAuthorException;
import com.simpleblog.exception.PostConflictException;
import com.simpleblog.exception.PostNotFoundException;
import com.simpleblog.repository.CircleRepository;
import com.simpleblog.repository.CirclePostRepository;
import com.simpleblog.repository.PostRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Moves a post of the requester to another circle (be/apispec.yaml, movePost): the result is a draft of the target circle. The checks
 * run before any write, so a refused move changes nothing. Kept apart from {@link PostService}, which is size-limited.
 */
@Service
public class CirclePostMover {

	private final PostRepository postRepository;

	private final CircleRepository circleRepository;

	private final CirclePostRepository linkRepository;

	private final SlugEncoder slugEncoder;

	private final UserService userService;

	private final CirclePostViewers circlePostViewers;

	private final CircleAccess access;

	private final InlineCommentKeeper commentKeeper;

	private final PostAccess postAccess;

	private final BookmarkService bookmarkService;

	private final CacheRefresh cacheRefresh;

	private final ApplicationEventPublisher events;

	private final Clock clock;

	public CirclePostMover(PostRepository postRepository, CircleRepository circleRepository, CirclePostRepository linkRepository,
			SlugEncoder slugEncoder, UserService userService, CirclePostViewers circlePostViewers, CircleAccess access,
			InlineCommentKeeper commentKeeper, PostAccess postAccess, BookmarkService bookmarkService, CacheRefresh cacheRefresh,
			ApplicationEventPublisher events, Clock clock) {
		this.postRepository = postRepository;
		this.circleRepository = circleRepository;
		this.linkRepository = linkRepository;
		this.slugEncoder = slugEncoder;
		this.userService = userService;
		this.circlePostViewers = circlePostViewers;
		this.access = access;
		this.commentKeeper = commentKeeper;
		this.postAccess = postAccess;
		this.bookmarkService = bookmarkService;
		this.cacheRefresh = cacheRefresh;
		this.events = events;
		this.clock = clock;
	}

	/** Moves the post with this slug to the circle of the input, in the order of the spec; the answer is the moved post. */
	@Transactional
	public PostBody move(String postSlug, PostMoveInput input) {
		long userId = this.userService.currentWriterId();
		requireInput(input);
		Post found = authorOf(postSlug, userId);
		Membership target = this.access.lockedMembershipOf(input.circleSlug(), userId);
		CircleAccess.requirePermission(target, CirclePermission.PUBLISH);
		lockLinkedCircles(found);
		Post post = this.postRepository.lockedById(found.id()).orElseThrow(() -> new PostNotFoundException(postSlug));
		requireVersion(post, input.version());
		List<CirclePost> links = this.linkRepository.findByPostId(post.id());
		requireMovable(post, links, target.circle().id());
		requireCommentsFit(input, links);
		applyMove(post, links, target, input, userId);
		return this.postAccess.bodyOf(post, userId, this.bookmarkService.bookmarkIdOf(userId, post.id()));
	}

	/** Replaces the links with the one to the target circle, and the body and status with a draft; the audit is in both circles. */
	private void applyMove(Post post, List<CirclePost> links, Membership target, PostMoveInput input, long userId) {
		LocalDateTime now = siteNow();
		boolean withComments = Boolean.TRUE.equals(input.includeComments());
		LocalDateTime listed = withComments && !links.isEmpty() ? links.get(0).listedDatetime() : now;
		links.forEach((link) -> this.linkRepository.deleteLinkOf(link.circleId(), post.id()));
		this.linkRepository.save(CirclePost.of(target.circle().id(), post.id(), listed, target.circle().allowCoedit()));
		String content = withComments ? post.content() : this.commentKeeper.withoutComments(post);
		post.revise(post.title(), post.slug(), content, post.hashTags(), PostSource.EDITOR, now, userId);
		post.moveTo(PostStatus.DRAFT, now);
		this.postRepository.saveAndFlush(post);
		links.forEach((link) -> this.events.publishEvent(AuditEvent.ofCirclePost(userId, link.circleId(), post.id(), AuditAction.POST_MOVE)));
		this.events.publishEvent(AuditEvent.ofCirclePost(userId, target.circle().id(), post.id(), AuditAction.POST_MOVE));
		this.cacheRefresh.afterPostChange();
		this.events.publishEvent(new PostSaved(post.id()));
	}

	/** A post the requester may read, of the type post; another author's is 403, and a draft of another author is not found. */
	private Post authorOf(String slug, long userId) {
		Post post = this.postRepository.post(this.slugEncoder.encode(slug))
			.filter((found) -> found.type() == PostType.POST && this.circlePostViewers.readableBy(found, userId))
			.orElseThrow(() -> new PostNotFoundException(slug));
		if (!post.editableBy(userId)) {
			throw new NotPostAuthorException(slug);
		}
		return post;
	}

	/** The circles the post is listed in are locked in ascending id order before the post row, the project's lock order. */
	private void lockLinkedCircles(Post post) {
		this.linkRepository.listOfCircleIdsOf(post.id()).stream().sorted().forEach(this.circleRepository::lockedById);
	}

	private static void requireVersion(Post post, long version) {
		if (!post.version().equals(version)) {
			throw new PostConflictException(PostConflict.from(post));
		}
	}

	/** A published post, a post in several circles, a private post in no circle, and a move to the circle it is in, are 409. */
	private static void requireMovable(Post post, List<CirclePost> links, long targetId) {
		boolean inTarget = links.stream().anyMatch((link) -> link.circleId().equals(targetId));
		boolean blocked = post.status() == PostStatus.PUBLISH || links.size() > 1
			|| (post.status() == PostStatus.PRIVATE && links.isEmpty());
		if (blocked || inTarget) {
			throw new LinkedPostStatusException(post.id());
		}
	}

	/** Comments can only go with a post that is listed in a circle. */
	private static void requireCommentsFit(PostMoveInput input, List<CirclePost> links) {
		if (Boolean.TRUE.equals(input.includeComments()) && links.isEmpty()) {
			throw new InvalidPostException("includeComments is true for a post in no circle");
		}
	}

	private static void requireInput(PostMoveInput input) {
		if (input == null || input.circleSlug() == null || input.circleSlug().isBlank() || input.includeComments() == null
				|| input.version() == null) {
			throw new InvalidPostException("circleSlug, includeComments and version are required");
		}
	}

	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
