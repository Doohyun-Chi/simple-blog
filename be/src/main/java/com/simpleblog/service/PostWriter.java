package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

import com.simpleblog.component.CacheRefresh;
import com.simpleblog.component.CircleAccess.Membership;
import com.simpleblog.component.PostIntegrations;
import com.simpleblog.dto.ChangeActor;
import com.simpleblog.dto.ChangeEvent;
import com.simpleblog.dto.PostInput;
import com.simpleblog.dto.PostSaved;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostSource;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.entity.PostType;
import com.simpleblog.entity.UserSetting;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.repository.PostTemplateRepository;
import com.simpleblog.repository.UserSettingRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Turns the input of a save into the stored row: the status, the nick name, the integrations, the row of the template list, the circle
 * link, the audit entry and PostBodyChanged; and the steps after a save that are the same for a new post and an update. Called by
 * {@link PostService}, which keeps the checks and the transaction.
 */
@Component
public class PostWriter {

	private final PostRepository postRepository;

	private final PostTemplateRepository templateRepository;

	private final UserSettingRepository settingRepository;

	private final Clock clock;

	private final ApplicationEventPublisher events;

	private final PostAuditor auditor;

	private final PostIntegrations integrations;

	private final CirclePostService circlePosts;

	private final UserService userService;

	private final MediaService mediaService;

	private final CacheRefresh cacheRefresh;

	private final PostInputRules rules;

	public PostWriter(PostRepository postRepository, PostTemplateRepository templateRepository, UserSettingRepository settingRepository,
			Clock clock, ApplicationEventPublisher events, PostAuditor auditor, PostIntegrations integrations,
			CirclePostService circlePosts, UserService userService, MediaService mediaService, CacheRefresh cacheRefresh,
			PostInputRules rules) {
		this.postRepository = postRepository;
		this.templateRepository = templateRepository;
		this.settingRepository = settingRepository;
		this.clock = clock;
		this.events = events;
		this.auditor = auditor;
		this.integrations = integrations;
		this.circlePosts = circlePosts;
		this.userService = userService;
		this.mediaService = mediaService;
		this.cacheRefresh = cacheRefresh;
		this.rules = rules;
	}

	/**
	 * Stores a new draft of the author, linked to the circle of the input when it has one, and returns the stored row. The circle's
	 * membership is looked up first, so the lock it takes is held before the first write.
	 */
	Post insert(long authorId, PostInput input, String slug, PostSource source) {
		Membership membership = input.circleSlug() == null ? null : this.circlePosts.membershipToPublish(input.circleSlug(), authorId);
		LocalDateTime now = siteNow();
		Post post = Post.draftOf(authorId, input.title(), slug, input.content(), input.hashTags(), source, now);
		post.signedAs(nickOf(authorId));
		applyStatus(post, input, now);
		Post saved = this.postRepository.save(post);
		this.integrations.keep(saved.id(), input.integrations(), now);
		if (membership != null) {
			this.circlePosts.linkNew(membership, authorId, saved, input.status(), now);
		}
		this.auditor.created(authorId, saved);
		return saved;
	}

	/**
	 * Stores the change of an existing post: title, slug, content, status, integrations and the template row, then the audit entry, and
	 * PostBodyChanged when the title or the content changed.
	 */
	void revise(Post post, PostInput input, String newSlug, PostSource source) {
		LocalDateTime now = siteNow();
		PostStatus before = post.status();
		String titleBefore = post.title();
		String contentBefore = post.content();
		post.revise(input.title(), newSlug, input.content(), input.hashTags(), source, now, this.userService.currentViewerId());
		post.signedAs(nickOf(this.userService.currentViewerId()));
		applyStatus(post, input, now);
		this.integrations.keep(post.id(), input.integrations(), now);
		followTemplate(post);
		this.postRepository.saveAndFlush(post);
		this.auditor.updated(this.userService.currentViewerId(), post, before);
		if (!Objects.equals(titleBefore, post.title()) || !Objects.equals(contentBefore, post.content())) {
			this.events.publishEvent(new ChangeEvent.PostBodyChanged(post.id(), ChangeActor.current(this.userService.currentViewerId())));
		}
	}

	/**
	 * The steps after a save, the same for a new post and an update: the media no longer used is discarded, the caches are refreshed, and
	 * PostSaved goes out.
	 */
	void publishSaved(long userId, Post post, PostInput input) {
		this.mediaService.discardUnused(userId, this.rules.replacedMediaOf(input));
		this.cacheRefresh.afterPostChange();
		this.events.publishEvent(new PostSaved(post.id()));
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

}
