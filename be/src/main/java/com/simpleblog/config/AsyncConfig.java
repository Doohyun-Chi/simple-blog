package com.simpleblog.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Runs {@code @Async} methods, such as the Slack message about a new user (SignUpNotifier), off the request thread. The post
 * processing has an executor of its own, {@link #POST_PROCESSING_EXECUTOR}, so it never takes the threads of the others.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

	public static final String POST_PROCESSING_EXECUTOR = "postProcessingExecutor";

	public static final String NOTIFICATION_EXECUTOR = "notificationExecutor";

	/**
	 * The notifications of the changes, one at a time and in the order of the changes: its queue is the in-memory queue of the design.
	 * On shutdown it finishes what is queued, within 30 seconds, so a deploy loses less; what is left after that is lost.
	 */
	@Bean(name = NOTIFICATION_EXECUTOR, autowireCandidate = false)
	public ThreadPoolTaskExecutor notificationExecutor() {
		ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
		executor.setCorePoolSize(1);
		executor.setMaxPoolSize(1);
		executor.setThreadNamePrefix("notification-");
		executor.setWaitForTasksToCompleteOnShutdown(true);
		executor.setAwaitTerminationSeconds(30);
		return executor;
	}

	/**
	 * At most {@code concurrent.max} posts are processed at once; the others wait in the queue of the executor, which is kept in
	 * memory, so what waits when the server stops is lost. It is no autowire candidate: otherwise Spring Boot would see an executor
	 * of ours and not create its {@code applicationTaskExecutor}, which the other {@code @Async} methods run on.
	 */
	@Bean(name = POST_PROCESSING_EXECUTOR, autowireCandidate = false)
	public ThreadPoolTaskExecutor postProcessingExecutor(@Value("${concurrent.max:4}") int max) {
		ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
		executor.setCorePoolSize(max);
		executor.setMaxPoolSize(max);
		executor.setThreadNamePrefix("post-processing-");
		return executor;
	}

}
