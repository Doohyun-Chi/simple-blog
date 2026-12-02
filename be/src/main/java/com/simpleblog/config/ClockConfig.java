package com.simpleblog.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The site's clock. The site's time zone, Asia/Seoul (KST): the zone of every stored date and of the dates API readers see. */
@Configuration
public class ClockConfig {

	public static final ZoneId SITE_ZONE = ZoneId.of("Asia/Seoul");

	@Bean
	public Clock siteClock() {
		return Clock.system(SITE_ZONE);
	}

}
