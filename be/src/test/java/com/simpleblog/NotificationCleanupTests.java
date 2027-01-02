package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import com.simpleblog.repository.NotificationRepository;
import com.simpleblog.service.NotificationCleanup;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;

/**
 * The daily removal of the read alerts older than a month, by created time (architecture-for-notification, Data Model). The clock is
 * fixed on 2027-01-02 10:00 KST, so the border is 2026-12-02 10:00:00: an alert created exactly then is kept.
 */
@SpringBootTest
@Transactional
class NotificationCleanupTests {

	private static final Clock NOW = Clock.fixed(Instant.parse("2027-01-02T01:00:00Z"), ZoneId.of("Asia/Seoul"));

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private NotificationRepository repository;

	@Autowired
	private PlatformTransactionManager transactions;

	@Test
	void anOldReadAlertIsRemoved() {
		insert(1001, "2026-11-01 10:00:00", "2026-11-02 10:00:00");
		new NotificationCleanup(this.repository, NOW, this.transactions).removeOldRead();
		assertThat(remaining()).doesNotContain(1001L);
	}

	@Test
	void anOldUnreadAlertIsKept() {
		insert(1002, "2026-11-01 10:00:00", null);
		new NotificationCleanup(this.repository, NOW, this.transactions).removeOldRead();
		assertThat(remaining()).contains(1002L);
	}

	@Test
	void aRecentReadAlertIsKept() {
		insert(1003, "2026-12-20 10:00:00", "2026-12-21 10:00:00");
		new NotificationCleanup(this.repository, NOW, this.transactions).removeOldRead();
		assertThat(remaining()).contains(1003L);
	}

	@Test
	void theBorderIsOneMonthByCreatedTime() {
		insert(1004, "2026-12-02 10:00:00", "2026-12-02 11:00:00");
		insert(1005, "2026-12-02 09:59:59", "2026-12-02 11:00:00");
		new NotificationCleanup(this.repository, NOW, this.transactions).removeOldRead();
		assertThat(remaining()).contains(1004L).doesNotContain(1005L);
	}

	/** An alert of one user about one post, created at this time; read at this time, or unread when null. */
	private void insert(long id, String created, String read) {
		this.jdbcTemplate.update("insert into tb_user_inbox (ID, USER_ID, POST_ID, ACTOR_ID, ACTOR_KIND, CREATED_DATETIME, TITLE,"
				+ " MESSAGE, PUBLISHED_DATETIME, READ_DATETIME) values (?, 102, 10, 101, 'USER', ?, '글 내용이 바뀌었습니다', 'old', ?, ?)",
				id, created, created, read);
	}

	private List<Long> remaining() {
		return this.jdbcTemplate.queryForList("select id from tb_user_inbox where id between 1001 and 1005", Long.class);
	}

}
