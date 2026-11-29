package com.simpleblog.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.simpleblog.repository.PostSocialRepository;

/**
 * Removes the cancelled likes every hour, so that cancelling never deletes a row at once (see the blog post
 * architecture-for-social-features). A like cancelled within the last hour is kept a while longer: its time still turns
 * away an older request that reaches the consumer late.
 */
@Service
public class SocialCleanup {

	private static final Logger log = LoggerFactory.getLogger(SocialCleanup.class);

	private static final Duration KEPT_FOR = Duration.ofHours(1);

	private final PostSocialRepository socialRepository;

	private final Clock clock;

	public SocialCleanup(PostSocialRepository socialRepository, Clock clock) {
		this.socialRepository = socialRepository;
		this.clock = clock;
	}

	/** Removes the likes cancelled more than an hour ago; answers how many. Runs at the start of every hour. */
	@Scheduled(cron = "0 0 * * * *")
	@Transactional
	public int removeCancelled() {
		LocalDateTime before = LocalDateTime.now(this.clock.withZone(ZoneOffset.UTC)).minus(KEPT_FOR);
		int removed = this.socialRepository.deleteCancelledBefore(before);
		log.info("Removed {} cancelled likes asked about before {} UTC", removed, before);
		return removed;
	}

}
