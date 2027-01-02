package com.simpleblog.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.simpleblog.component.AccessKeyGenerator;
import com.simpleblog.component.CacheRefresh;
import com.simpleblog.component.CircleAccess;
import com.simpleblog.component.CircleAccess.Membership;
import com.simpleblog.component.CirclePostOwnership;
import com.simpleblog.component.CommentAnchors;
import com.simpleblog.component.CommentLinks;
import com.simpleblog.component.InlineCommentAccess;
import com.simpleblog.component.PostIntegrations;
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
import com.simpleblog.entity.UserSetting;
import com.simpleblog.exception.DuplicatePostSlugException;
import com.simpleblog.exception.InvalidPostException;
import com.simpleblog.exception.LinkedPostStatusException;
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

	private final CirclePostRepository linkRepository;

	private final PostInlineCommentRepository commentRepository;

	private final CirclePostOwnership ownership;

	private final UserService userService;

	private final InlineCommentAccess commentAccess;

	private final PostInputRules rules;

	private final CommentLinks commentLinks;

	private final AccessKeyGenerator keyGenerator;

	private final UserSettingRepository settingRepository;

	private final PostAuditor auditor;

	private final CacheRefresh cacheRefresh;

	private final ApplicationEventPublisher events;

	private final PostIntegrations integrations;

	public CirclePostCopier(PostRepository postRepository, CirclePostRepository linkRepository,
			PostInlineCommentRepository commentRepository, CirclePostOwnership ownership, UserService userService,
			InlineCommentAccess commentAccess, PostInputRules rules, CommentLinks commentLinks, AccessKeyGenerator keyGenerator,
			UserSettingRepository settingRepository, PostAuditor auditor, CacheRefresh cacheRefresh, ApplicationEventPublisher events,
			PostIntegrations integrations) {
		this.postRepository = postRepository;
		this.linkRepository = linkRepository;
		this.commentRepository = commentRepository;
		this.ownership = ownership;
		this.userService = userService;
		this.commentAccess = commentAccess;
		this.rules = rules;
		this.commentLinks = commentLinks;
		this.keyGenerator = keyGenerator;
		this.settingRepository = settingRepository;
		this.auditor = auditor;
		this.cacheRefresh = cacheRefresh;
		this.events = events;
		this.integrations = integrations;
	}

	/** Copies the post with this slug to the circle of the input; the answer is the new draft, 201. */
	@Transactional
	public PostSummary copy(String sourceSlug, PostCopyInput input) {
		long userId = this.userService.currentWriterId();
		requireInput(input);
		Post source = this.ownership.authorOf(sourceSlug, userId);
		Membership target = this.ownership.lockedTargetOf(input.circleSlug(), source, userId);
		CircleAccess.requirePermission(target, CirclePermission.PUBLISH);
		List<CirclePost> links = this.linkRepository.findByPostId(source.id());
		CirclePostOwnership.requireCommentsFit(input.includeComments(), links);
		String slug = this.rules.storedSlugOf(new PostInput(source.title(), input.slug(), "", null, null, null, null, null, null));
		requireNotInTarget(links, target.circle().id(), source.id());
		if (this.postRepository.slugInUse(slug)) {
			throw new DuplicatePostSlugException(input.slug());
		}
		return create(source, slug, target, links, input, userId);
	}

	private PostSummary create(Post source, String slug, Membership target, List<CirclePost> links, PostCopyInput input, long userId) {
		LocalDateTime now = this.ownership.siteNow();
		boolean withComments = Boolean.TRUE.equals(input.includeComments());
		List<PostInlineComment> roots = withComments ? shownRootsOf(source) : List.of();
		LocalDateTime listed = withComments ? this.commentAccess.shownSince(source) : now;
		Post saved = saveCopy(
				source,
				slug,
				target,
				listed,
				roots,
				userId,
				now);
		return publishCopy(
				source,
				saved,
				target,
				links,
				userId);
	}

	/** Saves the copy with its content, integrations, circle link and threads; the roots and their keys are those the copy shows. */
	private Post saveCopy(Post source, String slug, Membership target, LocalDateTime listed, List<PostInlineComment> roots,
			long userId, LocalDateTime now) {
		Map<String, String> keys = newKeysOf(roots);
		String content = contentOf(source, roots, keys);
		Post copy = Post.draftOf(userId, source.title(), slug, content, source.hashTags(), PostSource.EDITOR, now);
		copy.signedAs(nickOf(userId));
		Post saved = this.postRepository.save(copy);
		this.integrations.copy(source.id(), saved.id(), now);
		this.linkRepository.save(CirclePost.of(target.circle().id(), saved.id(), listed, target.circle().allowCoedit()));
		copyThreads(source, saved.id(), roots, keys);
		return saved;
	}

	/** The audit entries of the copy, the caches refreshed and PostSaved published; the answer is the copy's summary. */
	private PostSummary publishCopy(Post source, Post saved, Membership target, List<CirclePost> links, long userId) {
		links.forEach((link) -> this.events.publishEvent(AuditEvent.ofCirclePost(userId, link.circleId(), source.id(), AuditAction.POST_COPY)));
		this.events.publishEvent(AuditEvent.ofCirclePost(userId, target.circle().id(), saved.id(), AuditAction.POST_COPY));
		this.auditor.created(userId, saved);
		this.cacheRefresh.afterPostChange();
		this.events.publishEvent(new PostSaved(saved.id()));
		return new PostSummary(saved.id(), saved.title(), saved.slug(), saved.status(), saved.createdAt(), saved.publishedAt(),
				saved.authorNick()).withCanEdit(true);
	}

	/** The roots the source shows, anchored to the body or on the whole post; a comment shows only when made after the listing. */
	private List<PostInlineComment> shownRootsOf(Post source) {
		LocalDateTime since = this.commentAccess.shownSince(source);
		return this.commentRepository.listOfCommentsOf(source.id()).stream()
			.filter((comment) -> comment.parentId() == null)
			.filter((comment) -> InlineCommentAccess.isShown(comment, since))
			.toList();
	}

	private Map<String, String> newKeysOf(List<PostInlineComment> roots) {
		Map<String, String> keys = new HashMap<>();
		roots.stream().filter((root) -> root.anchorKey() != null).forEach((root) -> keys.put(root.anchorKey(), this.keyGenerator.key()));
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
			String key = root.anchorKey() == null ? null : keys.get(root.anchorKey());
			PostInlineComment copy = PostInlineComment.copyOf(copyId, key, null, root);
			rootIds.put(root.id(), this.commentRepository.save(copy).id());
		}
		LocalDateTime since = this.commentAccess.shownSince(source);
		this.commentRepository.listOfCommentsOf(source.id()).stream()
			.filter((reply) -> reply.parentId() != null && rootIds.containsKey(reply.parentId()) && InlineCommentAccess.isShown(reply, since))
			.forEach((reply) -> this.commentRepository.save(PostInlineComment.copyOf(copyId, null, rootIds.get(reply.parentId()), reply)));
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


}
