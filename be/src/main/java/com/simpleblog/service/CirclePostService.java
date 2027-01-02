package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.simpleblog.component.CircleAccess.Membership;
import com.simpleblog.component.CircleAccess;
import com.simpleblog.component.PostAuthorship;
import com.simpleblog.component.PostLikes;
import com.simpleblog.component.PostListRows;
import com.simpleblog.dto.AuditEvent;
import com.simpleblog.dto.ChangeActor;
import com.simpleblog.dto.ChangeEvent;
import com.simpleblog.dto.CircleCoedit;
import com.simpleblog.dto.CircleCoeditInput;
import com.simpleblog.dto.CirclePostInput;
import com.simpleblog.dto.PostList;
import com.simpleblog.dto.PostListView;
import com.simpleblog.dto.PostSummary;
import com.simpleblog.entity.AuditAction;
import com.simpleblog.entity.CirclePermission;
import com.simpleblog.entity.CirclePost;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.entity.PostType;
import com.simpleblog.exception.CircleConflictException;
import com.simpleblog.exception.CircleForbiddenException;
import com.simpleblog.exception.CircleNotFoundException;
import com.simpleblog.exception.InvalidCircleException;
import com.simpleblog.exception.InvalidPostQueryException;
import com.simpleblog.repository.CirclePostRepository;
import com.simpleblog.repository.OffsetPage;
import com.simpleblog.repository.PostRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The posts listed in a circle, as in be/apispec.yaml: publish to a circle, the list, and unlink. */
@Service
public class CirclePostService {

	private static final int MIN_LIMIT = 1;

	private static final int MAX_LIMIT = 100;

	private final CircleAccess access;

	private final CirclePostRepository linkRepository;

	private final PostRepository postRepository;

	private final PostLikes likes;

	private final PostListRows postRows;

	private final PostAuthorship authorship;

	private final Clock clock;

	private final ApplicationEventPublisher events;

	public CirclePostService(CircleAccess access, CirclePostRepository linkRepository, PostRepository postRepository, PostLikes likes,
			PostListRows postRows, PostAuthorship authorship, Clock clock, ApplicationEventPublisher events) {
		this.access = access;
		this.linkRepository = linkRepository;
		this.postRepository = postRepository;
		this.likes = likes;
		this.postRows = postRows;
		this.authorship = authorship;
		this.clock = clock;
		this.events = events;
	}

	/**
	 * Lists the post in the circle and makes it private. The circle is locked before the permission is read, and every check runs
	 * before any write, so a refused request changes nothing.
	 */
	@Transactional
	public PostSummary publish(String slug, long userId, CirclePostInput input) {
		Membership membership = this.access.lockedMembershipOf(slug, userId);
		CircleAccess.requirePermission(membership, CirclePermission.PUBLISH);
		Long postId = requiredPostId(input);
		Post post = this.postRepository.lockedById(postId)
			.filter((found) -> found.type() == PostType.POST && found.editableBy(userId))
			.orElseThrow(() -> new CircleNotFoundException("No post of yours has the id " + postId));
		requireNotPublished(post);
		Long circleId = membership.circle().id();
		if (this.linkRepository.existsByCircleIdAndPostId(circleId, postId)) {
			throw new CircleConflictException("The post is already listed in this circle");
		}
		LocalDateTime now = siteNow();
		this.linkRepository.save(CirclePost.of(circleId, postId, now, membership.circle().allowCoedit()));
		this.events.publishEvent(AuditEvent.ofCirclePost(userId, circleId, postId, AuditAction.POST_LINK));
		this.events.publishEvent(new ChangeEvent.CirclePostShared(circleId, postId, ChangeActor.current(userId)));
		post.moveTo(PostStatus.PRIVATE, now);
		return summaryOf(post).withCanEdit(true);
	}

	/**
	 * The membership of a user who creates a post in the circle: the circle is locked and PUBLISH is checked. It runs before the post
	 * is written, so a refused creation writes nothing.
	 */
	public Membership membershipToPublish(String slug, long userId) {
		Membership membership = this.access.lockedMembershipOf(slug, userId);
		CircleAccess.requirePermission(membership, CirclePermission.PUBLISH);
		return membership;
	}

	/**
	 * Lists the new post in the circle of the membership. A draft is listed without an audit row (its creation is recorded with no
	 * circle); a private one is published there at once, which is recorded as a link here and as a publish by the auditor.
	 */
	public void linkNew(Membership membership, long userId, Post post, PostStatus status, LocalDateTime now) {
		long circleId = membership.circle().id();
		this.linkRepository.save(CirclePost.of(circleId, post.id(), now, membership.circle().allowCoedit()));
		if (status == PostStatus.PRIVATE) {
			this.events.publishEvent(AuditEvent.ofCirclePost(userId, circleId, post.id(), AuditAction.POST_LINK));
		}
	}

	/**
	 * The posts listed in the circle, published and private, and the requester's own drafts, to a member who holds VIEW. The card
	 * view also has the thumbnail and the excerpt of each post, with the thumbnail made absolute against the origin.
	 */
	@Transactional(readOnly = true)
	public PostList listOfCirclePosts(String slug, long userId, Integer limit, int offset, PostListView view,
			String origin) {
		validate(limit, offset);
		Membership membership = this.access.membershipOf(slug, userId);
		List<PostSummary> rows = rowsOf(membership.circle().id(), userId, view, origin, pageOf(limit, offset));
		boolean hasNext = limit != null && rows.size() > limit;
		List<PostSummary> page = hasNext ? rows.subList(0, limit) : rows;
		return new PostList(this.authorship.withCanEdit(this.likes.withLikes(page, userId), userId), hasNext);
	}

	private List<PostSummary> rowsOf(Long circleId, long userId, PostListView view, String origin, OffsetPage page) {
		if (view == PostListView.CARD) {
			return this.postRows.withAbsoluteThumbnails(this.linkRepository.listOfCircleCards(circleId, userId, page), origin);
		}
		return this.linkRepository.listOfCirclePosts(circleId, userId, page);
	}

	/**
	 * Removes the link of the post to the circle. The author or a PUBLISH holder may do it. The post becomes a draft when no link
	 * remains, and stays private when links to other circles remain.
	 */
	@Transactional
	public void unlink(String slug, long userId, long postId) {
		Membership membership = this.access.lockedMembershipOf(slug, userId);
		Post post = this.postRepository.lockedById(postId)
			.orElseThrow(() -> new CircleNotFoundException("No post is listed in this circle with the id " + postId));
		requireDraftAuthor(post, userId);
		requireAuthorOrPublisher(post, membership, userId);
		if (this.linkRepository.deleteLinkOf(membership.circle().id(), postId) == 0) {
			throw new CircleNotFoundException("The post is not listed in this circle");
		}
		if (this.linkRepository.countByPostId(postId) == 0) {
			post.moveTo(PostStatus.DRAFT, siteNow());
		}
		this.events.publishEvent(AuditEvent.ofCirclePost(userId, membership.circle().id(), postId, AuditAction.POST_UNLINK));
	}

	/**
	 * Sets whether the members who hold EDIT in the circle may update the body of the post listed in it. Only the author may set
	 * it; a non-member, and a post that is not listed in this circle, are not found. The circle is locked first, and a refused
	 * request changes nothing.
	 */
	@Transactional
	public CircleCoedit setCoedit(String slug, long userId, long postId, CircleCoeditInput input) {
		requireAllowCoedit(input);
		Membership membership = this.access.lockedMembershipOf(slug, userId);
		Post post = this.postRepository.findById(postId).orElseThrow(() -> notListed(postId));
		CirclePost link = this.linkRepository.findByCircleIdAndPostId(membership.circle().id(), postId)
			.orElseThrow(() -> notListed(postId));
		if (!post.editableBy(userId)) {
			throw new CircleForbiddenException("Only the author may set the co-editing of the post");
		}
		link.changeCoedit(input.allowCoedit());
		this.events.publishEvent(AuditEvent.ofPost(userId, postId, AuditAction.COEDIT_CHANGE));
		return new CircleCoedit(postId, link.allowCoedit());
	}

	private static CircleNotFoundException notListed(long postId) {
		return new CircleNotFoundException("No post is listed in this circle with the id " + postId);
	}

	private static void requireAllowCoedit(CircleCoeditInput input) {
		if (input == null || input.allowCoedit() == null) {
			throw new InvalidCircleException("allowCoedit is required");
		}
	}

	/** A draft of a circle is its author's only: to anyone else it is as if it were not listed (architecture-for-circle #141). */
	private static void requireDraftAuthor(Post post, long userId) {
		if (post.status() == PostStatus.DRAFT && !post.editableBy(userId)) {
			throw new CircleNotFoundException("No post is listed in this circle with the id " + post.id());
		}
	}

	private void requireAuthorOrPublisher(Post post, Membership membership, long userId) {
		boolean author = post.editableBy(userId);
		if (!author && !membership.member().can(CirclePermission.PUBLISH)) {
			throw new CircleForbiddenException("Only the author or a PUBLISH holder may unlink the post");
		}
	}

	private void requireNotPublished(Post post) {
		if (post.status() == PostStatus.PUBLISH) {
			throw new CircleConflictException("A published post must be made a draft before it is listed in a circle");
		}
	}

	private static Long requiredPostId(CirclePostInput input) {
		if (input == null || input.postId() == null) {
			throw new InvalidCircleException("postId is required");
		}
		return input.postId();
	}

	private static void validate(Integer limit, int offset) {
		if (limit != null && (limit < MIN_LIMIT || limit > MAX_LIMIT)) {
			throw new InvalidPostQueryException("limit must be from " + MIN_LIMIT + " to " + MAX_LIMIT);
		}
		if (offset < 0) {
			throw new InvalidPostQueryException("offset must not be negative");
		}
	}

	private static OffsetPage pageOf(Integer limit, int offset) {
		return new OffsetPage(offset, limit == null ? Integer.MAX_VALUE : limit + 1);
	}

	private static PostSummary summaryOf(Post post) {
		return new PostSummary(post.id(), post.title(), post.slug(), post.status(), post.createdAt(), post.publishedAt(),
				post.authorNick());
	}

	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
