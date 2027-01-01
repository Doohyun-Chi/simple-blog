package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.simpleblog.component.MediaCopier;
import com.simpleblog.component.MediaCopier.CopiedContent;
import com.simpleblog.component.MediaSlug;
import com.simpleblog.component.PostFieldRules;
import com.simpleblog.component.PostIntegrations;
import com.simpleblog.component.SlugEncoder;
import com.simpleblog.component.TemplatePattern;
import com.simpleblog.dto.PostSaved;
import com.simpleblog.dto.TemplateInput;
import com.simpleblog.dto.TemplateList;
import com.simpleblog.dto.TemplatePost;
import com.simpleblog.dto.TemplatePostInput;
import com.simpleblog.dto.TemplateSummary;
import com.simpleblog.dto.TemplateUpdate;
import com.simpleblog.entity.IntegrationType;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostSource;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.entity.PostTemplate;
import com.simpleblog.entity.PostType;
import com.simpleblog.entity.UserSetting;
import com.simpleblog.exception.DuplicatePostSlugException;
import com.simpleblog.exception.InvalidPostException;
import com.simpleblog.exception.NotPostAuthorException;
import com.simpleblog.exception.PostNotFoundException;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.repository.PostTemplateRepository;
import com.simpleblog.repository.UserSettingRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Templates: rows of TB_POST of type template that new posts start from, with their TB_POST_TEMPLATE rows. Making a template
 * from a post and a post from a template copy the content and its images, so neither ever changes the other.
 */
@Service
public class TemplateService {

	/** The most templates of each group the list holds, as be/apispec.yaml says. */
	private static final int LIST_MAX = 50;

	/** The size of TB_POST_TEMPLATE.PURPOSE, VARCHAR(500) in be/db/TB_POST_TEMPLATE.sql. */
	private static final int PURPOSE_MAX_LENGTH = 500;

	private final PostRepository postRepository;

	private final PostTemplateRepository templateRepository;

	private final UserSettingRepository settingRepository;

	private final MediaCopier mediaCopier;

	private final MediaSlug mediaSlug;

	private final PostFieldRules fieldRules;

	private final SlugEncoder slugEncoder;

	private final TemplatePattern patterns;

	private final UserService userService;

	private final Clock clock;

	private final ApplicationEventPublisher events;

	private final PostIntegrations integrations;

	public TemplateService(PostRepository postRepository, PostTemplateRepository templateRepository,
			UserSettingRepository settingRepository, MediaCopier mediaCopier, MediaSlug mediaSlug, PostFieldRules fieldRules,
			SlugEncoder slugEncoder, TemplatePattern patterns, UserService userService, Clock clock, ApplicationEventPublisher events,
			PostIntegrations integrations) {
		this.postRepository = postRepository;
		this.templateRepository = templateRepository;
		this.settingRepository = settingRepository;
		this.mediaCopier = mediaCopier;
		this.mediaSlug = mediaSlug;
		this.fieldRules = fieldRules;
		this.slugEncoder = slugEncoder;
		this.patterns = patterns;
		this.userService = userService;
		this.clock = clock;
		this.events = events;
		this.integrations = integrations;
	}

	/**
	 * The signed-in user's own templates, then the published templates of others; each group newest first, with its author's nick
	 * and the title and slug a post started from it today would get.
	 */
	@Transactional(readOnly = true)
	public TemplateList listOfTemplates() {
		long viewerId = this.userService.currentWriterId();
		Pageable first = Pageable.ofSize(LIST_MAX);
		List<PostTemplate> templates = Stream.concat(this.templateRepository.listOfTemplatesOf(viewerId, first).stream(),
				this.templateRepository.listOfPublishedTemplatesExceptOf(viewerId, first).stream()).toList();
		Set<Long> userIds = templates.stream().map(PostTemplate::authorId).collect(Collectors.toCollection(HashSet::new));
		userIds.add(viewerId);
		Map<Long, String> nicks = nicksOf(userIds);
		Map<Long, List<IntegrationType>> connected = this.integrations.mapOf(templates.stream().map(PostTemplate::postId).toList());
		return new TemplateList(templates.stream()
			.map((template) -> summaryOf(template, viewerId, nicks.get(template.authorId()), nicks.get(viewerId),
					connected.getOrDefault(template.postId(), List.of())))
			.toList());
	}

	/** The template as the list shows it, its patterns filled with today's date and the nick name of the user starting a post. */
	private TemplateSummary summaryOf(PostTemplate template, long viewerId, String author, String viewerNick,
			List<IntegrationType> connected) {
		return TemplateSummary.from(template, viewerId, author, this.patterns.titleOf(template.titlePattern(), viewerNick),
				this.patterns.slugOf(template.slugPattern()), connected);
	}

	/** The nick names these users have set; a user who has set none is left out. */
	private Map<Long, String> nicksOf(Set<Long> userIds) {
		return this.settingRepository.findAllByUserIdIn(userIds).stream()
			.filter((setting) -> setting.nick() != null)
			.collect(Collectors.toMap(UserSetting::userId, UserSetting::nick));
	}

	/** The nick name the user has set, null when there is none. */
	private String nickOf(long userId) {
		return this.settingRepository.findById(userId).map(UserSetting::nick).orElse(null);
	}

	/** Creates a draft template of the signed-in user, empty or a copy of their own post or template with its images. */
	@Transactional
	public TemplateSummary createTemplate(TemplateInput input) {
		long authorId = this.userService.currentWriterId();
		String slug = freeSlugOf(input.slug());
		requireValidFields(input.name(), input.purpose(), input.titlePattern(), input.slugPattern());
		Post source = input.sourceSlug() == null ? null : ownPostOf(input.sourceSlug(), authorId);
		CopiedContent copied = source == null ? new CopiedContent("", List.of())
				: this.mediaCopier.copy(source.content(), authorId, (image) -> this.mediaSlug.copiedForTemplate(image, slug));
		LocalDateTime now = siteNow();
		Post template = Post.templateOf(authorId, input.name(), slug, copied.content(), source == null ? null : source.hashTags(), PostSource.EDITOR,
				now);
		template.signedAs(nickOf(authorId));
		Post saved = this.postRepository.save(template);
		if (source != null) {
			this.integrations.copy(source.id(), saved.id(), now);
		}
		PostTemplate row = this.templateRepository
			.save(PostTemplate.of(saved, input.name(), purposeOf(input.purpose()), input.titlePattern(), input.slugPattern()));
		this.events.publishEvent(new PostSaved(saved.id()));
		return summaryOf(row, authorId, nickOf(authorId), nickOf(authorId), this.integrations.listOf(saved.id()));
	}

	/**
	 * Replaces the name, purpose and patterns of the signed-in user's own template; the title of its TB_POST row follows the name.
	 */
	@Transactional
	public TemplateSummary updateTemplate(String slug, TemplateUpdate update) {
		long authorId = this.userService.currentWriterId();
		Post template = ownPostOf(slug, authorId);
		PostTemplate row = Optional.of(template)
			.filter((found) -> found.type() == PostType.TEMPLATE)
			.flatMap((found) -> this.templateRepository.findById(found.id()))
			.orElseThrow(() -> new PostNotFoundException(slug));
		requireValidFields(update.name(), update.purpose(), update.titlePattern(), update.slugPattern());
		if (!update.name().equals(template.title())) {
			template.revise(update.name(), template.slug(), template.content(), null, PostSource.EDITOR, siteNow(), authorId);
			this.events.publishEvent(new PostSaved(template.id()));
		}
		row.change(update.name(), purposeOf(update.purpose()), update.titlePattern(), update.slugPattern());
		row.follow(template);
		return summaryOf(row, authorId, nickOf(authorId), nickOf(authorId), this.integrations.listOf(template.id()));
	}

	/**
	 * Copies a template the signed-in user may read, with its images, for a new post with this title and slug; the placeholders of
	 * its hash tags are filled with today's date and the user's nick name. No row of TB_POST is made: the writer saves the post
	 * with the answer.
	 */
	@Transactional
	public TemplatePost createPostOf(String slug, TemplatePostInput input) {
		long writerId = this.userService.currentWriterId();
		Post template = this.postRepository.post(this.slugEncoder.encode(slug))
			.filter((found) -> found.type() == PostType.TEMPLATE)
			.filter((found) -> found.status() == PostStatus.PUBLISH || found.editableBy(writerId))
			.orElseThrow(() -> new PostNotFoundException(slug));
		this.fieldRules.requireValidTitle(input.title());
		String postSlug = freeSlugOf(input.slug());
		CopiedContent copied = this.mediaCopier.copy(template.content(), writerId,
				(image) -> this.mediaSlug.copiedForPost(image, postSlug));
		String hashTags = this.patterns.hashTagsOf(template.hashTags(), nickOf(writerId));
		return new TemplatePost(copied.content(), Objects.requireNonNullElse(hashTags, ""), copied.slugs(),
				this.integrations.listOf(template.id()));
	}

	/** The post or template with this slug, which must be the user's own. */
	private Post ownPostOf(String slug, long userId) {
		Post post = this.postRepository.post(this.slugEncoder.encode(slug)).orElseThrow(() -> new PostNotFoundException(slug));
		if (!post.editableBy(userId)) {
			throw new NotPostAuthorException(slug);
		}
		return post;
	}

	/** Checks a new slug against the slug rule and that no row of TB_POST has it, and returns it. */
	private String freeSlugOf(String slug) {
		String checked = this.fieldRules.requireValidSlug(slug);
		if (this.postRepository.slugInUse(checked)) {
			throw new DuplicatePostSlugException(slug);
		}
		return checked;
	}

	private void requireValidFields(String name, String purpose, String titlePattern, String slugPattern) {
		this.fieldRules.requireValidTitle(name);
		if (purpose != null && purpose.codePointCount(0, purpose.length()) > PURPOSE_MAX_LENGTH) {
			throw new InvalidPostException("purpose is too long: it is limited to " + PURPOSE_MAX_LENGTH);
		}
		this.patterns.requireValid(titlePattern, slugPattern);
	}

	/** The purpose to keep: null for none or a blank one. */
	private static String purposeOf(String purpose) {
		return purpose == null || purpose.isBlank() ? null : purpose.strip();
	}

	/** Now in KST, in whole seconds like the spec's date format. */
	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
