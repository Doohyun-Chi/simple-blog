package com.simpleblog.config;

import java.time.Duration;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Local, in-memory caches (Caffeine). The feed, the sitemap and the post list an anonymous visitor gets without a query and the highlights are cached;
 * each expires a fixed time after it was loaded, and all are dropped when a post changes. The post list keeps at most
 * {@link #POST_LIST_MAX_ENTRIES} pages, as every limit and offset is a page of its own.
 */
@Configuration
@EnableCaching
public class CacheConfig {

	public static final String FEED_CACHE = "feed";

	public static final String SITEMAP_CACHE = "sitemap";

	public static final String POST_LIST_CACHE = "postList";

	public static final String HIGHLIGHT_CACHE = "highlights";

	private static final int POST_LIST_MAX_ENTRIES = 1000;

	/** The 30 limits of the highlights, for each of a few origins (the frontend and backend hosts, and local ones). */
	private static final int HIGHLIGHT_MAX_ENTRIES = 120;

	@Bean
	public CacheManager cacheManager(@Value("${simpleblog.feed.cache-timeout:24h}") Duration cacheTimeout,
			@Value("${simpleblog.post-list.cache-timeout:24h}") Duration postListTimeout,
			@Value("${simpleblog.highlight.cache-timeout:10m}") Duration highlightTimeout) {
		CaffeineCacheManager manager = new CaffeineCacheManager(FEED_CACHE, SITEMAP_CACHE);
		manager.setCaffeine(Caffeine.newBuilder().expireAfterWrite(cacheTimeout));
		manager.registerCustomCache(POST_LIST_CACHE,
				Caffeine.newBuilder().expireAfterWrite(postListTimeout).maximumSize(POST_LIST_MAX_ENTRIES).build());
		manager.registerCustomCache(HIGHLIGHT_CACHE,
				Caffeine.newBuilder().expireAfterWrite(highlightTimeout).maximumSize(HIGHLIGHT_MAX_ENTRIES).build());
		return manager;
	}

}
