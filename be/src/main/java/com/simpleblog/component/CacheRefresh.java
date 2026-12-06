package com.simpleblog.component;

import com.simpleblog.config.CacheConfig;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Drops the cached feed, sitemap, post list and highlights so the next request reads the posts again. Called when a post is created, changed or deleted.
 * Inside a transaction it waits for the commit: dropping it earlier could let a request in between cache the old posts
 * again. A rolled back transaction changed nothing, so it leaves the cache alone.
 */
@Component
public class CacheRefresh {

	private final CacheManager cacheManager;

	public CacheRefresh(CacheManager cacheManager) {
		this.cacheManager = cacheManager;
	}

	public void afterPostChange() {
		runAfterCommit(this::dropCaches);
	}

	/**
	 * Drops the post list and the highlights, the only caches that hold what the post processing writes. The processing has
	 * committed by now, so nothing waits for a transaction.
	 */
	public void afterPostProcessed() {
		this.cacheManager.getCache(CacheConfig.POST_LIST_CACHE).clear();
		this.cacheManager.getCache(CacheConfig.HIGHLIGHT_CACHE).clear();
	}

	/** Runs the action once the transaction commits, or right away when there is no transaction. */
	private static void runAfterCommit(Runnable action) {
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			action.run();
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				action.run();
			}
		});
	}

	private void dropCaches() {
		this.cacheManager.getCache(CacheConfig.FEED_CACHE).clear();
		this.cacheManager.getCache(CacheConfig.SITEMAP_CACHE).clear();
		this.cacheManager.getCache(CacheConfig.POST_LIST_CACHE).clear();
		this.cacheManager.getCache(CacheConfig.HIGHLIGHT_CACHE).clear();
	}

}
