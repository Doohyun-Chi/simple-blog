package com.simpleblog.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Runs the {@code @Scheduled} jobs, such as the hourly cleanup of cancelled likes (SocialCleanup). */
@Configuration
@EnableScheduling
public class SchedulingConfig {

}
