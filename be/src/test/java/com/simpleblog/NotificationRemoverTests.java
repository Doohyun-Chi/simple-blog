package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import com.simpleblog.dto.PostDeleted;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.junit.jupiter.api.Test;

/** Deleting a post removes the alerts about it, and leaves the alerts about other posts (architecture-for-notification, #4). */
@SpringBootTest
@Transactional
class NotificationRemoverTests {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private ApplicationEventPublisher events;

	@Test
	void deletingAPostRemovesItsAlertsOnly() {
		insert(9001, 9020L);
		insert(9002, 9021L);
		this.events.publishEvent(new PostDeleted(9020L));
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_user_inbox where id = 9001", Long.class)).isZero();
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_user_inbox where id = 9002", Long.class)).isEqualTo(1);
	}

	private void insert(long id, long postId) {
		this.jdbcTemplate.update("insert into tb_user_inbox (ID, USER_ID, POST_ID, ACTOR_ID, ACTOR_KIND, CREATED_DATETIME,"
				+ " PUBLISHED_DATETIME, TITLE, MESSAGE) values (?, 102, ?, 101, 'USER', '2026-12-04 10:00:00',"
				+ " '2026-12-04 10:00:00', '글 내용이 바뀌었습니다', 'm')", id, postId);
	}

}
