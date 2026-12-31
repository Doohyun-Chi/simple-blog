package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.simpleblog.component.AccessKeyGenerator;
import com.simpleblog.component.CacheRefresh;
import com.simpleblog.component.CircleAccess;
import com.simpleblog.component.CircleAccess.Membership;
import com.simpleblog.component.CirclePostViewers;
import com.simpleblog.component.CommentAnchors;
import com.simpleblog.component.CommentLinks;
import com.simpleblog.component.InlineCommentAccess;
import com.simpleblog.component.SlugEncoder;
import com.simpleblog.dto.AuditEvent;
import com.simpleblog.dto.PostCopyInput;
import com.simpleblog.dto.PostInput;
import com.simpleblog.dto.PostSaved;
import com.simpleblog.dto.PostSummary;
import com.simpleblog.entity.AuditAction;
import com.simpleblog.entity.CirclePermission;
import com.simpleblog.entity.CirclePost;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostInlineComment;
import com.simpleblog.entity.PostSource;
import com.simpleblog.entity.PostType;
import com.simpleblog.entity.UserSetting;
import com.simpleblog.exception.DuplicatePostSlugException;
import com.simpleblog.exception.InvalidPostException;
import com.simpleblog.exception.LinkedPostStatusException;
import com.simpleblog.exception.NotPostAuthorException;
import com.simpleblog.exception.PostNotFoundException;
import com.simpleblog.repository.CircleRepository;
import com.simpleblog.repository.CirclePostRepository;
import com.simpleblog.repository.PostInlineCommentRepository;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.repository.UserSettingRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Copies a post of the requester to a circle (be/apispec.yaml, createPostCopy): a new draft of the target circle with its own slug,
 * no likes and its own history. Images are shared, not copied. Kept apart from {@link PostService}, which is size-limited.
 */
@Service
public class CirclePostCopier {

	private final PostRepository postRepository;

	private final CircleRepository circleRepository;

	private final CirclePostRepository linkRepository;

	private final PostInlineCommentRepository commentRepository;

	private final SlugEncoder slugEncoder;

	private final UserService userService;

	private final CirclePostViewers circlePostViewers;

	private final CircleAccess access;

	private final InlineCommentAccess commentAccess;

	private final PostInputRules rules;

	private final CommentLinks commentLinks;

	private final AccessKeyGenerator keyGenerator;

	private final UserSettingRepository settingRepository;

	private final PostAuditor auditor;

	private final CacheRefresh cacheRefresh;

	private final ApplicationEventPublisher events;

	private final Clock clock;

	public CirclePostCopier(PostRepository postRepository, CircleRepository circleRepository, CirclePostRepository linkRepository,
			PostInlineCommentRepository commentRepository, SlugEncoder slugEncoder, UserService userService,
			CirclePostViewers circlePostViewers, CircleAccess access, InlineCommentAccess commentAccess, PostInputRules rules,
			CommentLinks commentLinks, AccessKeyGenerator keyGenerator, UserSettingRepository settingRepository, PostAuditor auditor,
			CacheRefresh cacheRefresh, ApplicationEventPublisher events, Clock clock) {
		this.postRepository = postRepository;
		this.circleRepository = circleRepository;
		this.linkRepository = linkRepository;
		this.commentRepository = commentRepository;
		this.slugEncoder = slugEncoder;
		this.userService = userService;
		this.circlePostViewers = circlePostViewers;
		this.access = access;
		this.commentAccess = commentAccess;
		this.rules = rules;
		this.commentLinks = commentLinks;
		this.keyGenerator = keyGenerator;
		this.settingRepository = settingRepository;
		this.auditor = auditor;
		this.cacheRefresh = cacheRefresh;
		this.events = events;
		this.clock = clock;
	}

	/** Copies the post with this slug to the circle of the input; the answer is the new draft, 201. */
	@Transactional
	public PostSummary copy(String sourceSlug, PostCopyInput input) {
		long userId = this.userService.currentWriterId();
		requireInput(input);
		Post source = authorOf(sourceSlug, userId);
		Membership target = this.access.lockedMembershipOf(input.circleSlug(), userId);
		CircleAccess.requirePermission(target, CirclePermission.PUBLISH);
		lockLinkedCircles(source);
		List<CirclePost> links = this.linkRepository.findByPostId(source.id());
		requireCommentsFit(input, links);
		requireNotInTarget(links, target.circle().id(), source.id());
		String slug = this.rules.storedSlugOf(new PostInput(source.title(), input.slug(), "", null, null, null, null, null));
		if (this.postRepository.slugInUse(slug)) {
			throw new DuplicatePostSlugException(input.slug());
		}
		return create(source, slug, target, links, input, userId);
	}

	private PostSummary create(Post source, String slug, Membership target, List<CirclePost> links, PostCopyInput input, long userId) {
		LocalDateTime now = siteNow();
		boolean withComments = Boolean.TRUE.equals(input.includeComments());
		List<PostInlineComment> roots = withComments ? shownRootsOf(source) : List.of();
		Map<String, String> keys = newKeysOf(roots);
		String content = contentOf(source, roots, keys);
		Post copy = Post.draftOf(userId, source.title(), slug, content, source.hashTags(), PostSource.EDITOR, now);
		copy.signedAs(nickOf(userId));
		Post saved = this.postRepository.save(copy);
		this.linkRepository.save(CirclePost.of(target.circle().id(), saved.id(), now, target.circle().allowCoedit()));
		copyThreads(source, saved.id(), roots, keys);
		links.forEach((link) -> this.events.publishEvent(AuditEvent.ofCirclePost(userId, link.circleId(), source.id(), AuditAction.POST_COPY)));
		this.events.publishEvent(AuditEvent.ofCirclePost(userId, target.circle().id(), saved.id(), AuditAction.POST_COPY));
		this.auditor.created(userId, saved);
		this.cacheRefresh.afterPostChange();
		this.events.publishEvent(new PostSaved(saved.id()));
		return new PostSummary(saved.id(), saved.title(), saved.slug(), saved.status(), saved.createdAt(), saved.publishedAt(),
				saved.authorNick()).withCanEdit(true);
	}

	/** The roots shown on the source, which have a comment link in the body; a comment shows only when made after the listing. */
	private List<PostInlineComment> shownRootsOf(Post source) {
		LocalDateTime since = this.commentAccess.shownSince(source);
		return this.commentRepository.listOfCommentsOf(source.id()).stream()
			.filter((comment) -> comment.parentId() == null && comment.anchorKey() != null)
			.filter((comment) -> isShown(comment, since))
			.toList();
	}

	private static boolean isShown(PostInlineComment comment, LocalDateTime since) {
		return since != null && comment.createdAt().isAfter(since);
	}

	private Map<String, String> newKeysOf(List<PostInlineComment> roots) {
		Map<String, String> keys = new HashMap<>();
		roots.forEach((root) -> keys.put(root.anchorKey(), this.keyGenerator.key()));
		return keys;
	}

	/**
	 * The body of the copy: the links of the copied roots point at their new keys; every other comment link is unwrapped to its text,
	 * so the copy has no link to a comment it does not carry.
	 */
	private String contentOf(Post source, List<PostInlineComment> roots, Map<String, String> keys) {
		String kept = CommentAnchors.keep(source.content(), roots, this.commentLinks::urlOf).content();
		for (Map.Entry<String, String> entry : keys.entrySet()) {
			kept = kept.replace("/comment/" + entry.getKey() + "\"", "/comment/" + entry.getValue() + "\"");
		}
		return kept;
	}

	/** The copied roots first, then the shown replies to them, so each reply finds the new id of its root. */
	private void copyThreads(Post source, long copyId, List<PostInlineComment> roots, Map<String, String> keys) {
		Map<Long, Long> rootIds = new HashMap<>();
		for (PostInlineComment root : roots) {
			PostInlineComment copy = PostInlineComment.copyOf(copyId, keys.get(root.anchorKey()), null, root);
			rootIds.put(root.id(), this.commentRepository.save(copy).id());
		}
		LocalDateTime since = this.commentAccess.shownSince(source);
		this.commentRepository.listOfCommentsOf(source.id()).stream()
			.filter((reply) -> reply.parentId() != null && rootIds.containsKey(reply.parentId()) && isShown(reply, since))
			.forEach((reply) -> this.commentRepository.save(PostInlineComment.copyOf(copyId, null, rootIds.get(reply.parentId()), reply)));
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

	private void lockLinkedCircles(Post post) {
		this.linkRepository.listOfCircleIdsOf(post.id()).stream().sorted().forEach(this.circleRepository::lockedById);
	}

	private static void requireCommentsFit(PostCopyInput input, List<CirclePost> links) {
		if (Boolean.TRUE.equals(input.includeComments()) && links.isEmpty()) {
			throw new InvalidPostException("includeComments is true for a post in no circle");
		}
	}

	/** A copy into a circle the source is already listed in is 409. */
	private static void requireNotInTarget(List<CirclePost> links, long targetId, long postId) {
		if (links.stream().anyMatch((link) -> link.circleId().equals(targetId))) {
			throw new LinkedPostStatusException(postId);
		}
	}

	private static void requireInput(PostCopyInput input) {
		if (input == null || input.circleSlug() == null || input.circleSlug().isBlank() || input.slug() == null
				|| input.includeComments() == null) {
			throw new InvalidPostException("circleSlug, slug and includeComments are required");
		}
	}

	private String nickOf(long userId) {
		return this.settingRepository.findById(userId).map(UserSetting::nick).orElse(null);
	}

	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
