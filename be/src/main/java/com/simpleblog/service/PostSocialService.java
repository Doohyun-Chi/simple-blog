package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.simpleblog.component.SlugEncoder;
import com.simpleblog.component.SocialQueue;
import com.simpleblog.dto.LikeReceipt;
import com.simpleblog.dto.PostLike;
import com.simpleblog.dto.SocialRequest;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostSocial;
import com.simpleblog.entity.PostSocialStat;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.entity.PostType;
import com.simpleblog.entity.SocialAction;
import com.simpleblog.exception.PostNotFoundException;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.repository.PostSocialRepository;
import com.simpleblog.repository.PostSocialStatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Likes, as the blog post architecture-for-social-features plans them: a request is queued with a key issued for it, and
 * {@link #apply} applies the queued requests one at a time. A request is applied once only (its key), never over a newer
 * one of the same user and post (its time), and the count changes only when a like starts or stops standing.
 */
@Service
public class PostSocialService {

	private static final Logger log = LoggerFactory.getLogger(PostSocialService.class);

	private final PostRepository postRepository;

	private final PostSocialRepository socialRepository;

	private final PostSocialStatRepository statRepository;

	private final SocialQueue socialQueue;

	private final SlugEncoder slugEncoder;

	private final UserService userService;

	private final Clock clock;

	public PostSocialService(PostRepository postRepository, PostSocialRepository socialRepository,
			PostSocialStatRepository statRepository, SocialQueue socialQueue, SlugEncoder slugEncoder, UserService userService,
			Clock clock) {
		this.postRepository = postRepository;
		this.socialRepository = socialRepository;
		this.statRepository = statRepository;
		this.socialQueue = socialQueue;
		this.slugEncoder = slugEncoder;
		this.userService = userService;
		this.clock = clock;
	}

	/** Queues a like or its cancellation of a published post by the signed-in user, and answers the key issued for it. */
	@Transactional(readOnly = true)
	public LikeReceipt request(String slug, SocialAction action) {
		Post post = this.postRepository.post(this.slugEncoder.encode(slug))
			.filter((found) -> found.status() == PostStatus.PUBLISH && found.type() == PostType.POST)
			.orElseThrow(() -> new PostNotFoundException(slug));
		String issuedKey = UUID.randomUUID().toString();
		SocialRequest request = new SocialRequest(post.id(), this.userService.currentWriterId(), issuedKey, action, this.clock.instant());
		log.info("[like-debug] sending to queue {}", request);
		long start = System.nanoTime();
		this.socialQueue.send(request);
		log.info("[like-debug] sent to queue key={} in {} ms", issuedKey, (System.nanoTime() - start) / 1_000_000);
		return new LikeReceipt(issuedKey);
	}

	/** The likes of a post the requester may read, whether they like it, and whether the request with the key is applied. */
	@Transactional(readOnly = true)
	public PostLike like(String slug, String issuedKey) {
		long viewerId = this.userService.currentViewerId();
		Post post = this.postRepository.post(this.slugEncoder.encode(slug))
			.filter((found) -> found.status() == PostStatus.PUBLISH || found.editableBy(viewerId))
			.orElseThrow(() -> new PostNotFoundException(slug));
		int count = this.statRepository.findByPostId(post.id()).map(PostSocialStat::socialCount).orElse(0);
		Optional<PostSocial> mine = viewerId == UserService.ANONYMOUS ? Optional.empty()
				: this.socialRepository.findByPostIdAndUserId(post.id(), viewerId);
		Boolean applied = issuedKey == null ? null : mine.map((social) -> issuedKey.equals(social.issuedKey())).orElse(false);
		if (issuedKey != null) {
			log.info("[like-debug] checked key={} viewer={} post={} applied={} storedKey={}", issuedKey, viewerId, post.id(), applied,
					mine.map(PostSocial::issuedKey).orElse(null));
		}
		return new PostLike(count, mine.map(PostSocial::valid).orElse(false), applied);
	}

	/**
	 * Applies a queued request. One for a post deleted since, one already applied and one older than the request last
	 * applied for the same user and post change nothing.
	 */
	@Transactional
	public void apply(SocialRequest request) {
		if (!this.postRepository.existsById(request.postId()) || this.socialRepository.existsByIssuedKey(request.issuedKey())) {
			return;
		}
		LocalDateTime requestedAt = LocalDateTime.ofInstant(request.requestedAt(), ZoneOffset.UTC);
		PostSocial social = this.socialRepository.findByPostIdAndUserId(request.postId(), request.userId())
			.orElseGet(() -> PostSocial.of(request.postId(), request.userId()));
		if (!social.precededBy(requestedAt)) {
			return;
		}
		boolean stood = social.valid();
		social.apply(request.issuedKey(), request.action().valid(), requestedAt);
		this.socialRepository.save(social);
		if (stood != social.valid()) {
			addToCount(request.postId(), social.valid() ? 1 : -1);
		}
	}

	/** Removes the likes and the count of a post that is deleted. */
	public void removeOfPost(long postId) {
		this.socialRepository.deleteOfPost(postId);
		this.statRepository.deleteOfPost(postId);
	}

	/** Adds to the post's count, making its row on the first like (a cancellation cannot come before a like). */
	private void addToCount(long postId, int delta) {
		if (this.statRepository.add(postId, delta) == 0) {
			this.statRepository.save(PostSocialStat.of(postId, Math.max(delta, 0)));
		}
	}

}
