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
