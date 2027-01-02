package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import com.simpleblog.component.AccessKeyGenerator;
import com.simpleblog.component.CacheRefresh;
import com.simpleblog.component.CommentAnchors;
import com.simpleblog.component.CommentLinks;
import com.simpleblog.component.InlineCommentAccess;
import com.simpleblog.dto.AuditEvent;
import com.simpleblog.dto.ChangeActor;
import com.simpleblog.dto.ChangeEvent;
import com.simpleblog.dto.Comment;
import com.simpleblog.dto.CommentCreation;
import com.simpleblog.dto.CommentInput;
import com.simpleblog.dto.CommentLocation;
import com.simpleblog.dto.CommentReplyInput;
import com.simpleblog.dto.CommentThread;
import com.simpleblog.dto.CommentThreadList;
import com.simpleblog.dto.CommentUpdateInput;
import com.simpleblog.entity.AuditAction;
import com.simpleblog.entity.AuthorKind;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostInlineComment;
import com.simpleblog.entity.UserSetting;
import com.simpleblog.exception.CommentNotFoundException;
import com.simpleblog.exception.InvalidCommentException;
import com.simpleblog.exception.NotCommentAuthorException;
import com.simpleblog.exception.PostConflictException;
import com.simpleblog.repository.PostInlineCommentRepository;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.repository.UserSettingRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The inline comments of a circle post: the threads, a root comment on a text of the body, replies, and resolving a thread. */
@Service
public class InlineCommentService {

	private static final int ANCHOR_TEXT_MAX = 1000;

	private static final int COMMENT_MAX = 4000;

	private final InlineCommentAccess access;

	private final PostInlineCommentRepository commentRepository;

	private final PostRepository postRepository;

	private final UserService userService;

	private final UserSettingRepository settingRepository;

	private final CommentLinks commentLinks;

	private final AccessKeyGenerator keyGenerator;

	private final PostService postService;

	private final CacheRefresh cacheRefresh;

	private final Clock clock;

	private final ApplicationEventPublisher events;

	public InlineCommentService(InlineCommentAccess access, PostInlineCommentRepository commentRepository, PostRepository postRepository,
			UserService userService,
			UserSettingRepository settingRepository, CommentLinks commentLinks, AccessKeyGenerator keyGenerator, PostService postService,
			CacheRefresh cacheRefresh, Clock clock, ApplicationEventPublisher events) {
		this.access = access;
		this.commentRepository = commentRepository;
		this.postRepository = postRepository;
		this.userService = userService;
		this.settingRepository = settingRepository;
		this.commentLinks = commentLinks;
		this.keyGenerator = keyGenerator;
		this.postService = postService;
		this.cacheRefresh = cacheRefresh;
		this.clock = clock;
		this.events = events;
	}

	/** The threads of the post, oldest first; {@code resolved} keeps only the threads in that state, null keeps all. */
	@Transactional(readOnly = true)
	public CommentThreadList threadsOf(String slug, Boolean resolved) {
		Post post = this.access.readable(slug, this.userService.currentViewerId());
		LocalDateTime since = this.access.shownSince(post);
		List<PostInlineComment> all = this.commentRepository.listOfCommentsOf(post.id()).stream()
				.filter((comment) -> InlineCommentAccess.isShown(comment, since)).toList();
		long viewerId = this.userService.currentViewerId();
		List<CommentThread> threads = all.stream().filter((comment) -> comment.parentId() == null)
				.filter((root) -> resolved == null || root.resolved() == resolved)
				.map((root) -> threadOf(root, all, viewerId)).toList();
		return new CommentThreadList(threads);
	}

	/**
	 * Adds a root comment on {@code anchorText} of the body: the body must be the version the client read, and the text must identify one
	 * place. The comment link and the comment are saved together; the version stays.
	 */
	@Transactional
	public CommentCreation create(String slug, CommentInput input) {
		long viewerId = this.userService.currentViewerId();
		requireCreateInput(input);
		Post post = this.access.lockedForWrite(slug, viewerId);
		int place = placeOf(post, input);
		PostInlineComment saved = saveRoot(post, input, viewerId, place);
		return new CommentCreation(rootView(saved, viewerId), post.version());
	}

	/** The place of the anchor in the body, when the client's version is the one the row has now and the text identifies one place. */
	private int placeOf(Post post, CommentInput input) {
		if (!input.version().equals(post.version())) {
			throw new PostConflictException(this.postService.latestOf(post.id()));
		}
		Optional<Integer> place = CommentAnchors.locate(post.content(), input.anchorText(), input.position());
		if (place.isEmpty()) {
			throw new PostConflictException(this.postService.latestOf(post.id()));
		}
		return place.get();
	}

	/** Wraps the anchor in the body with the comment's link, saves the root comment, and publishes its events and refreshes the caches. */
	private PostInlineComment saveRoot(Post post, CommentInput input, long viewerId, int place) {
		String key = this.keyGenerator.key();
		this.postRepository.changeContentKeepingVersion(post.id(), CommentAnchors.wrap(post.content(), place, input.anchorText(),
				this.commentLinks.urlOf(key)));
		PostInlineComment saved = this.commentRepository.save(PostInlineComment.root(post.id(), key, input.anchorText(), AuthorKind.USER,
				viewerId, input.comment(), siteNow()));
		this.events.publishEvent(AuditEvent.ofComment(viewerId, post.id(), saved.id(), AuditAction.COMMENT_CREATE));
		this.events.publishEvent(new ChangeEvent.CommentPosted(post.id(), saved.id(), new ChangeActor(viewerId, AuthorKind.USER)));
		this.cacheRefresh.afterPostChange();
		return saved;
	}

	/** Adds a reply to a root comment by a signed-in user; a reply to a reply is refused. The body does not change. */
	@Transactional
	public Comment reply(String slug, long commentId, CommentReplyInput input) {
		return reply(slug, commentId, input, AuthorKind.USER);
	}

	/** Adds a reply as the author of the given kind: a user on the web, an agent through MCP (the key's user is the author). */
	@Transactional
	public Comment reply(String slug, long commentId, CommentReplyInput input, AuthorKind kind) {
		long viewerId = this.userService.currentViewerId();
		requireText(input.comment(), COMMENT_MAX, "comment");
		Post post = this.access.lockedForWrite(slug, viewerId);
		PostInlineComment root = rootOf(post, commentId);
		PostInlineComment saved = this.commentRepository.save(PostInlineComment.reply(post.id(), root.id(), kind, viewerId,
				input.comment(), siteNow()));
		this.events.publishEvent(AuditEvent.ofComment(viewerId, post.id(), saved.id(), AuditAction.COMMENT_REPLY));
		this.events.publishEvent(new ChangeEvent.CommentPosted(post.id(), saved.id(), new ChangeActor(viewerId, kind)));
		return replyView(saved, root, viewerId);
	}

	/** Sets the state of a thread. Only the author of the post and the author of the root comment may do it. */
	@Transactional
	public Comment resolve(String slug, long commentId, CommentUpdateInput input) {
		long viewerId = this.userService.currentViewerId();
		if (input.resolved() == null) {
			throw new InvalidCommentException("resolved is required.");
		}
		Post post = this.access.lockedForWrite(slug, viewerId);
		PostInlineComment root = rootOf(post, commentId);
		if (!post.editableBy(viewerId) && root.authorId() != viewerId) {
			throw new NotCommentAuthorException(commentId);
		}
		root.resolve(input.resolved());
		this.events.publishEvent(AuditEvent.ofComment(viewerId, post.id(), root.id(), AuditAction.COMMENT_RESOLVE));
		return rootView(root, viewerId);
	}

	private PostInlineComment rootOf(Post post, long commentId) {
		PostInlineComment found = this.commentRepository.findByIdAndPostId(commentId, post.id())
				.filter((comment) -> InlineCommentAccess.isShown(comment, this.access.shownSince(post)))
				.orElseThrow(() -> new CommentNotFoundException(commentId));
		if (found.parentId() != null) {
			throw new InvalidCommentException("A reply cannot take a reply: answer the root comment " + found.parentId() + " instead.");
		}
		return found;
	}

	private static void requireCreateInput(CommentInput input) {
		if (input.version() == null || input.version() < 0) {
			throw new InvalidCommentException("version is required.");
		}
		requireText(input.anchorText(), ANCHOR_TEXT_MAX, "anchorText");
		requireText(input.comment(), COMMENT_MAX, "comment");
	}

	private static void requireText(String text, int max, String field) {
		if (text == null || text.isBlank() || text.codePointCount(0, text.length()) > max) {
			throw new InvalidCommentException(field + " is required, and at most " + max + " characters.");
		}
	}

	private CommentThread threadOf(PostInlineComment root, List<PostInlineComment> all, long viewerId) {
		List<Comment> replies = all.stream().filter((comment) -> root.id().equals(comment.parentId()))
				.map((reply) -> replyView(reply, root, viewerId)).toList();
		return new CommentThread(rootView(root, viewerId), replies);
	}

	private Comment rootView(PostInlineComment root, long viewerId) {
		String url = root.anchorKey() == null ? null : this.commentLinks.urlOf(root.anchorKey());
		return new Comment(root.id(), null, url, root.anchorText(), root.authorKind(), nickOf(root.authorId()), root.comment(),
				root.resolved(), root.authorId() == viewerId, root.createdAt());
	}

	private Comment replyView(PostInlineComment reply, PostInlineComment root, long viewerId) {
		return new Comment(reply.id(), root.id(), null, null, reply.authorKind(), nickOf(reply.authorId()), reply.comment(),
				root.resolved(), reply.authorId() == viewerId, reply.createdAt());
	}

	/** The post and the root comment of a comment link, with the rights of the thread read; an unknown key is 404. */
	@Transactional(readOnly = true)
	public CommentLocation locate(String anchorKey) {
		long viewerId = this.userService.currentViewerId();
		PostInlineComment root = this.commentRepository.findByAnchorKey(anchorKey)
				.orElseThrow(() -> new CommentNotFoundException(anchorKey));
		Post post = this.postRepository.findById(root.postId()).orElseThrow(() -> new CommentNotFoundException(anchorKey));
		this.access.readable(post, viewerId);
		if (!InlineCommentAccess.isShown(root, this.access.shownSince(post))) {
			throw new CommentNotFoundException(anchorKey);
		}
		return new CommentLocation(post.slug(), root.id());
	}

	private String nickOf(long userId) {
		return this.settingRepository.findById(userId).map(UserSetting::nick).orElse(null);
	}

	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
