package com.simpleblog.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Runs {@code @Async} methods, such as the Slack message about a new user (SignUpNotifier), off the request thread. */
@Configuration
@EnableAsync
public class AsyncConfig {

}
