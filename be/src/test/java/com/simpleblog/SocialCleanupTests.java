package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import com.simpleblog.service.SocialCleanup;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

/** The hourly cleanup, with the clock at 2026-11-29 10:00 UTC: only likes cancelled before 09:00 go. */
@SpringBootTest
@Transactional
@Sql(statements = """
		insert into tb_post_social (ID, POST_ID, USER_ID, ISSUED_KEY, IS_VALID, REQUESTED_DATETIME) values
		(1, 1, 101, 'k1', false, '2026-11-29 08:59:59'),
		(2, 1, 102, 'k2', false, '2026-11-29 09:00:01'),
		(3, 1, 103, 'k3', true, '2026-11-28 00:00:00');
		""")
class SocialCleanupTests {

	@TestConfiguration
	static class FixedClock {

		@Bean
		@Primary
		Clock fixedClock() {
			return Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneId.of("Asia/Seoul"));
		}

	}

	@Autowired
	private SocialCleanup cleanup;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void removesOnlyTheLikesCancelledMoreThanAnHourAgo() {
		assertThat(this.cleanup.removeCancelled()).isOne();
		assertThat(this.jdbcTemplate.queryForList("select ID from tb_post_social order by ID", Long.class)).containsExactly(2L, 3L);
	}

}
