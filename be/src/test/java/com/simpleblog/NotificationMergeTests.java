package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import com.simpleblog.dto.ChangeActor;
import com.simpleblog.dto.ChangeEvent.PostBodyChanged;
import com.simpleblog.entity.AuthorKind;
import com.simpleblog.service.NotificationMerger;
import com.simpleblog.service.PostBodyChangedProcessor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import jakarta.persistence.EntityManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

/**
 * The merge of the body change alerts, every five minutes (architecture-for-notification, #2 and #3): waiting changes of one user, post
 * and actor become one alert; an unread alert of the same kind is updated, and a read one is not, a new alert is shown instead.
 */
@SpringBootTest
@Transactional
@Sql(statements = { CircleFixtures.SQL, CirclePostFixtures.SQL })
class NotificationMergeTests {

	private static final ChangeActor CAPTAIN = new ChangeActor(101, AuthorKind.USER);

	private static final ChangeActor OWNER_AGENT = new ChangeActor(102, AuthorKind.AGENT);

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PostBodyChangedProcessor posts;

	@Autowired
	private NotificationMerger merger;

	@Autowired
	private EntityManager entities;

	@Test
	void waitingChangesOfTheSameActorBecomeOneShownAlert() {
		this.posts.process(new PostBodyChanged(10, CAPTAIN));
		this.posts.process(new PostBodyChanged(10, CAPTAIN));
		this.posts.process(new PostBodyChanged(10, CAPTAIN));
		this.merger.merge();
		this.entities.flush();
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_user_inbox where user_id = 102", Long.class)).isEqualTo(1);
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_user_inbox where published_datetime is not null", Long.class))
			.isEqualTo(1);
	}

	@Test
	void anUnreadAlertOfTheSameKindIsUpdatedNotDuplicated() {
		insertAlert(900, "published_datetime = '2026-12-04 10:00:00', read_datetime = null");
		this.posts.process(new PostBodyChanged(10, CAPTAIN));
		this.merger.merge();
		this.entities.flush();
		assertThat(countPublished()).isEqualTo(1);
		assertThat(this.jdbcTemplate.queryForObject("select created_datetime from tb_user_inbox where id = 900", java.sql.Timestamp.class))
			.isNotNull();
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_user_inbox where id = 900", Long.class)).isEqualTo(1);
	}

	@Test
	void theNewestUnreadAlertIsUpdatedWhenAnOlderOneWasSetUnread() {
		insertAlertAt(903, "2026-12-04 10:00:00");
		insertAlertAt(904, "2026-12-04 11:00:00");
		this.posts.process(new PostBodyChanged(10, CAPTAIN));
		this.merger.merge();
		this.entities.flush();
		assertThat(this.jdbcTemplate.queryForObject("select message from tb_user_inbox where id = 903", String.class)).isEqualTo("old");
		assertThat(this.jdbcTemplate.queryForObject("select message from tb_user_inbox where id = 904", String.class)).isNotEqualTo("old");
		assertThat(countPublished()).isEqualTo(2);
	}

	@Test
	void aReadAlertIsKeptAndANewOneIsShown() {
		insertAlert(901, "published_datetime = '2026-12-04 10:00:00', read_datetime = '2026-12-04 10:05:00'");
		this.posts.process(new PostBodyChanged(10, CAPTAIN));
		this.merger.merge();
		this.entities.flush();
		assertThat(this.jdbcTemplate.queryForObject("select read_datetime is not null from tb_user_inbox where id = 901", Boolean.class))
			.isTrue();
		assertThat(countPublished()).isEqualTo(2);
	}

	@Test
	void changesOfDifferentActorsAreNotMerged() {
		this.posts.process(new PostBodyChanged(10, CAPTAIN));
		this.posts.process(new PostBodyChanged(10, OWNER_AGENT));
		this.merger.merge();
		this.entities.flush();
		assertThat(countPublished()).isEqualTo(2);
	}

	@Test
	void anAlertOfAnotherTitleIsNotUpdatedByAMerge() {
		insertAlert(902, "published_datetime = '2026-12-04 10:00:00', read_datetime = null, title = '새 댓글이 달렸습니다'");
		this.posts.process(new PostBodyChanged(10, CAPTAIN));
		this.merger.merge();
		this.entities.flush();
		assertThat(countPublished()).isEqualTo(2);
	}

	private void insertAlert(long id, String state) {
		this.jdbcTemplate.update("insert into tb_user_inbox (ID, USER_ID, POST_ID, ACTOR_ID, ACTOR_KIND, CREATED_DATETIME, TITLE,"
				+ " MESSAGE, PUBLISHED_DATETIME, READ_DATETIME) values (" + id + ", 102, 10, 101, 'USER', '2026-12-04 10:00:00',"
				+ " '글 내용이 바뀌었습니다', 'old', null, null)");
		this.jdbcTemplate.update("update tb_user_inbox set " + state + " where id = " + id);
	}

	/** An unread, published alert of the same kind, created at this time. */
	private void insertAlertAt(long id, String created) {
		this.jdbcTemplate.update("insert into tb_user_inbox (ID, USER_ID, POST_ID, ACTOR_ID, ACTOR_KIND, CREATED_DATETIME, TITLE,"
				+ " MESSAGE, PUBLISHED_DATETIME, READ_DATETIME) values (" + id + ", 102, 10, 101, 'USER', '" + created + "',"
				+ " '글 내용이 바뀌었습니다', 'old', '" + created + "', null)");
	}

	private long countPublished() {
		return this.jdbcTemplate.queryForObject("select count(*) from tb_user_inbox where user_id = 102 and published_datetime is not null",
				Long.class);
	}

}
