package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import com.simpleblog.dto.ChangeActor;
import com.simpleblog.entity.AuthorKind;
import com.simpleblog.service.NotificationMerger;
import com.simpleblog.service.NotificationWriter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * The merge as the scheduler runs it: outside any test transaction, on rows already committed. The in-transaction tests of
 * {@link NotificationMergeTests} cannot show that the changes are written, so this one reads them back from a fresh query. Users 9102 and
 * the actor 9101 exist only here; the rows are removed afterwards.
 */
@SpringBootTest
class NotificationMergeCommitTests {

	private static final long USER = 9102;

	private static final long POST = 9010;

	@Autowired
	private NotificationWriter writer;

	@Autowired
	private NotificationMerger merger;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@AfterEach
	void removeCommittedRows() {
		this.jdbcTemplate.update("delete from tb_user_inbox where user_id = ?", USER);
	}

	@Test
	void waitingChangesAreMergedIntoOneShownAlertAndTheChangesAreWritten() {
		ChangeActor actor = new ChangeActor(9101, AuthorKind.USER);
		this.writer.waitForMerge(USER, POST, actor, "first");
		this.writer.waitForMerge(USER, POST, actor, "second");
		this.merger.merge();
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_user_inbox where user_id = ?", Long.class, USER)).isEqualTo(1);
		assertThat(this.jdbcTemplate.queryForObject("select message from tb_user_inbox where user_id = ?", String.class, USER))
			.isEqualTo("second");
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_user_inbox where user_id = ? and published_datetime is null",
				Long.class, USER)).isZero();
	}

}
