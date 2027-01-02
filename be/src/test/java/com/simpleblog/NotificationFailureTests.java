package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import com.simpleblog.dto.ChangeEvent.CommentPosted;
import com.simpleblog.dto.ChangeActor;
import com.simpleblog.entity.AuthorKind;
import com.simpleblog.service.CommentPostedProcessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * A failing notification is logged and goes no further: the change that was committed stays, and nothing reaches the caller
 * (architecture-for-notification, "알림 처리에 실패해도 원본 변경은 유지한다"). The change is committed here, so the test cleans up its rows.
 */
@SpringBootTest
class NotificationFailureTests {

	@MockitoSpyBean
	private CommentPostedProcessor comments;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private ApplicationEventPublisher events;

	@Autowired
	private PlatformTransactionManager transactions;

	@BeforeEach
	void aPostOfAnAuthor() {
		this.jdbcTemplate.update("insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME,"
				+ " MODIFIED_DATETIME) values (77, 'before', 'body', 'failure-post', 'post', 'publish', 102,"
				+ " '2026-12-02 00:00:00', '2026-12-02 00:00:00')");
	}

	@AfterEach
	void removeCommittedRows() {
		this.jdbcTemplate.update("delete from tb_user_inbox");
		this.jdbcTemplate.update("delete from tb_post where id = 77");
	}

	@Test
	void aFailedNotificationKeepsTheChangeAndTellsNoOne() {
		doThrow(new IllegalStateException("boom")).when(this.comments).process(any());
		new TransactionTemplate(this.transactions).executeWithoutResult((status) -> {
			this.jdbcTemplate.update("update tb_post set title = 'after' where id = 77");
			this.events.publishEvent(new CommentPosted(77, 1234, new ChangeActor(103, AuthorKind.USER)));
		});
		verify(this.comments, timeout(5000)).process(any());
		assertThat(this.jdbcTemplate.queryForObject("select title from tb_post where id = 77", String.class)).isEqualTo("after");
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_user_inbox", Long.class)).isZero();
	}

}
