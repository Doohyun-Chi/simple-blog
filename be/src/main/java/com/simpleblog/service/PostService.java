package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.UnaryOperator;

import com.simpleblog.component.CacheRefresh;
import com.simpleblog.component.InlineCommentKeeper;
import com.simpleblog.component.PostFieldRules;
import com.simpleblog.component.SlugEncoder;
import com.simpleblog.component.CirclePostViewers;
import com.simpleblog.component.PostAccess;
import com.simpleblog.dto.PostBody;
import com.simpleblog.dto.PostConflict;
import com.simpleblog.dto.PostDeleted;
import com.simpleblog.dto.PostInput;
import com.simpleblog.dto.PostSaved;
import com.simpleblog.dto.PostVersion;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostSource;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.entity.PostType;
import com.simpleblog.entity.UserSetting;
import com.simpleblog.exception.DuplicatePostSlugException;
import com.simpleblog.exception.InvalidPostException;
import com.simpleblog.exception.LinkedPostStatusException;
import com.simpleblog.exception.NotPostAuthorException;
import com.simpleblog.exception.PostNotFoundException;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.repository.PostTemplateRepository;
import com.simpleblog.repository.UserSettingRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostService {

	private final PostRepository postRepository;

	private final PostTemplateRepository templateRepository;

	private final SlugEncoder slugEncoder;

	private final UserService userService;

	private final CacheRefresh cacheRefresh;

	private final MediaService mediaService;

	private final BookmarkService bookmarkService;

	private final PostSocialService socialService;

	private final UserSettingRepository settingRepository;

	private final PostFieldRules fieldRules;

	private final Clock clock;

	private final ApplicationEventPublisher events;

	private final PostAuditor auditor;

	private final CirclePostViewers circlePostViewers;

	private final PostAccess postAccess;

	private final InlineCommentKeeper commentKeeper;

	/** The most slugs one save may name in PostInput.replacedMedia, as in be/apispec.yaml. */
	private static final int REPLACED_MEDIA_MAX = 100;

	public PostService(PostRepository postRepository, PostTemplateRepository templateRepository, SlugEncoder slugEncoder, UserService userService,
			CacheRefresh cacheRefresh, MediaService mediaService, BookmarkService bookmarkService, PostSocialService socialService,
			UserSettingRepository settingRepository, PostFieldRules fieldRules, Clock clock,
			ApplicationEventPublisher events, CirclePostViewers circlePostViewers, PostAccess postAccess,
			InlineCommentKeeper commentKeeper, PostAuditor auditor) {
		this.postRepository = postRepository;
		this.templateRepository = templateRepository;
		this.slugEncoder = slugEncoder;
		this.userService = userService;
		this.cacheRefresh = cacheRefresh;
		this.mediaService = mediaService;
		this.bookmarkService = bookmarkService;
		this.socialService = socialService;
		this.settingRepository = settingRepository;
		this.fieldRules = fieldRules;
		this.clock = clock;
		this.events = events;
		this.auditor = auditor;
		this.circlePostViewers = circlePostViewers;
		this.postAccess = postAccess;
		this.commentKeeper = commentKeeper;
	}

	/** A published post to anyone; a draft or private one only to its author, to anyone else it is as if it did not exist. */
	@Transactional(readOnly = true)
	public PostBody postBody(String slug) {
		long viewerId = this.userService.currentViewerId();
		return this.postRepository.post(this.slugEncoder.encode(slug))
			.filter((post) -> this.circlePostViewers.readableBy(post, viewerId))
			.map((post) -> this.auditor.read(viewerId, post))
			.map((post) -> this.postAccess.bodyOf(post, viewerId, bookmarkIdOf(viewerId, post)))
			.orElseThrow(() -> new PostNotFoundException(slug));
	}

	/** The version of a post to whoever may read it, see {@link #postBody}. */
	@Transactional(readOnly = true)
	public PostVersion postVersion(String slug) {
		long viewerId = this.userService.currentViewerId();
		return this.postRepository.post(this.slugEncoder.encode(slug))
			.filter((post) -> this.circlePostViewers.readableBy(post, viewerId))
			.map(PostVersion::from)
			.orElseThrow(() -> new PostNotFoundException(slug));
	}

	/** The post with this id as it is now, read in a transaction of its own: what a save that lost a race has to answer. */
	@Transactional(readOnly = true)
	public PostConflict latestOf(Object id) {
		return this.postRepository.findById((Long) id).map(PostConflict::from).orElseThrow(() -> new PostNotFoundException("#" + id));
	}

	/** Creates a draft post authored by the user of the current session. The slug must not be used by any row of TB_POST. */
	@Transactional
	public PostBody createPost(PostInput input, PostSource source) {
		long authorId = this.userService.currentWriterId();
		String slug = storedSlugOf(input);
		if (this.postRepository.slugInUse(slug)) {
			throw new DuplicatePostSlugException(input.slug());
		}
		LocalDateTime now = siteNow();
		Post post = Post.draftOf(authorId, input.title(), slug, input.content(), input.hashTags(), source, now);
		post.signedAs(nickOf(authorId));
		applyStatus(post, input, now);
		Post saved = this.postRepository.save(post);
		this.auditor.created(authorId, saved);
		this.mediaService.discardUnused(authorId, replacedMediaOf(input));
		this.cacheRefresh.afterPostChange();
		this.events.publishEvent(new PostSaved(saved.id()));
		return this.postAccess.bodyOf(saved, authorId, null);
	}

	/**
	 * Replaces title, slug and content of the post with the path slug; a different body slug renames it. Only its author,
	 * taken from the session of the current request, may do it, and only when {@code input.version()} is the version the row
	 * has now: otherwise nothing changes and the answer is a conflict with the latest post.
	 */
	@Transactional
	public PostBody updatePost(String slug, PostInput input, PostSource source) {
		requireVersion(input);
		Post post = this.postAccess.updatable(slug, input);
		requireStatusReachable(post, input);
		String newSlug = storedSlugOfUpdate(slug, input);
		if (this.postRepository.slugInUseExcept(newSlug, post.id())) {
			throw new DuplicatePostSlugException(input.slug());
		}
		if (!newSlug.equals(post.slug())) {
			this.bookmarkService.follow(post.id(), newSlug);
		}
		long viewerId = this.userService.currentViewerId();
		save(post, this.commentKeeper.keep(post, input), newSlug, source);
		this.mediaService.discardUnused(viewerId, replacedMediaOf(input));
		this.cacheRefresh.afterPostChange();
		this.events.publishEvent(new PostSaved(post.id()));
		return this.postAccess.bodyOf(post, viewerId, bookmarkIdOf(viewerId, post));
	}

	/**
	 * Changes the content of a draft post the current user wrote to what {@code edit} makes of the content it has now. The content
	 * is read here, after the version check and in the transaction of the save, so the edit never works on an older copy.
	 * Everything else of the post stays; the rules are those of {@link #updatePost}.
	 */
	@Transactional
	public PostBody reviseContent(String slug, long baseVersion, UnaryOperator<String> edit, PostSource source) {
		Post post = this.postAccess.bodyEditable(slug, baseVersion);
		if (post.type() != PostType.POST || post.status() != PostStatus.DRAFT) {
			throw new InvalidPostException("Only a draft post can be changed: " + slug);
		}
		PostInput input = new PostInput(post.title(), slug, edit.apply(post.content()), null, null, null, baseVersion);
		return updatePost(slug, input, source);
	}

	private void requireVersion(PostInput input) {
		if (input.version() == null || input.version() < 0) {
			throw new InvalidPostException("version is required");
		}
	}

	private void save(Post post, PostInput input, String newSlug, PostSource source) {
		LocalDateTime now = siteNow();
		PostStatus before = post.status();
		post.revise(input.title(), newSlug, input.content(), input.hashTags(), source, now, this.userService.currentViewerId());
		post.signedAs(nickOf(this.userService.currentViewerId()));
		applyStatus(post, input, now);
		followTemplate(post);
		this.postRepository.saveAndFlush(post);
		this.auditor.updated(this.userService.currentViewerId(), post, before);
	}

	/**
	 * Deletes the post, page or template with this slug on behalf of the user of the current session, who must be its author.
	 * A template's row of the template list goes with it, and its history once the deletion commits.
	 */
	@Transactional
	public void deletePost(String slug) {
		Post post = this.postRepository.post(this.slugEncoder.encode(slug))
			.orElseThrow(() -> new PostNotFoundException(slug));
		if (!post.editableBy(this.userService.currentViewerId())) {
			throw new NotPostAuthorException(slug);
		}
		this.bookmarkService.removeOfPost(post.id());
		this.socialService.removeOfPost(post.id());
		this.templateRepository.findById(post.id()).ifPresent(this.templateRepository::delete);
		this.events.publishEvent(new PostDeleted(post.id()));
		this.postRepository.delete(post);
		this.cacheRefresh.afterPostChange();
	}

	/** Keeps the template list's row of a template equal to the template just saved. */
	private void followTemplate(Post post) {
		if (post.type() == PostType.TEMPLATE) {
			this.templateRepository.findById(post.id()).ifPresent((template) -> template.follow(post));
		}
	}

	/** The nick name the user has set, null when there is none. */
	private String nickOf(long userId) {
		return this.settingRepository.findById(userId).map(UserSetting::nick).orElse(null);
	}

	/** The requester's bookmark of the post; an anonymous visitor has none. */
	private Long bookmarkIdOf(long viewerId, Post post) {
		return viewerId == UserService.ANONYMOUS ? null : this.bookmarkService.bookmarkIdOf(viewerId, post.id());
	}

	/** The images the input names as replaced, none when it names none. Checked with the other fields; see requireValidFields. */
	private List<String> replacedMediaOf(PostInput input) {
		return input.replacedMedia() == null ? List.of() : input.replacedMedia();
	}

	/** A status the post's place does not allow is refused with 409, see {@link PostStatus#reachableIn}. */
	private void requireStatusReachable(Post post, PostInput input) {
		if (input.status() != null && !post.status().reachableIn(input.status(), this.circlePostViewers.isListed(post.id()))) {
			throw new LinkedPostStatusException(post.id());
		}
	}

	/** Applies the status of the input when it has one; a first publish is recorded at {@code now}. */
	private void applyStatus(Post post, PostInput input, LocalDateTime now) {
		if (input.status() != null) {
			post.moveTo(input.status(), now);
		}
	}

	/** Now in KST, in whole seconds like the spec's date format. */
	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

	/**
	 * Like {@link #storedSlugOf}, except that a body slug equal to the path slug keeps the slug as it is stored without the
	 * slug rules, so a row migrated from WordPress with an underscore or non-ASCII characters in its slug can still be updated.
	 */
	private String storedSlugOfUpdate(String pathSlug, PostInput input) {
		if (input.slug() == null || !this.slugEncoder.encode(input.slug()).equals(this.slugEncoder.encode(pathSlug))) {
			return storedSlugOf(input);
		}
		requireValidFields(input);
		return this.slugEncoder.encode(pathSlug);
	}

	/** Checks the input against be/apispec.yaml and returns the slug in the stored form. */
	private String storedSlugOf(PostInput input) {
		requireValidFields(input);
		return this.fieldRules.requireValidSlug(input.slug());
	}

	private void requireValidFields(PostInput input) {
		this.fieldRules.requireValidTitle(input.title());
		this.fieldRules.requireValidHashTags(input.hashTags());
		requireValidStatus(input.status());
		if (replacedMediaOf(input).size() > REPLACED_MEDIA_MAX) {
			throw new InvalidPostException("replacedMedia names too many images: it is limited to " + REPLACED_MEDIA_MAX);
		}
		if (input.content() == null) {
			throw new InvalidPostException("content is required");
		}
	}

	private void requireValidStatus(PostStatus status) {
		if (status != null && !status.settable()) {
			throw new InvalidPostException("status must be draft or publish");
		}
	}

}
