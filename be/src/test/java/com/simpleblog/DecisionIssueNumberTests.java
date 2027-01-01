package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import com.simpleblog.dto.DecisionWriteView;
import com.simpleblog.entity.DecisionActor;
import com.simpleblog.service.DecisionWriteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

/**
 * The number of an issue: 1 for the first issue of a post and the next one after the highest of that post, so each post counts its own.
 * Post 1101 already holds issue 9001 as number 1 (DecisionFixtures). Inline fixture, rolled back.
 */
@SpringBootTest
@Transactional
@Sql(statements = DecisionFixtures.SQL)
class DecisionIssueNumberTests {

	private static final long OWNER = 1L;
	private static final long PLAN = 1101L;

	@Autowired
	private DecisionWriteService write;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void theFirstIssueOfASecondPostGetsOne() {
		this.jdbcTemplate.update("insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME,"
				+ " PUBLISHED_DATETIME, MODIFIED_DATETIME) values (1103, 'Second', 'body', 'second', 'post', 'publish', 1,"
				+ " '2020-01-01 00:00:00', '2020-01-02 00:00:00', '2020-01-02 00:00:00')");
		this.jdbcTemplate.update("insert into tb_post_integration (POST_ID, INTEGRATION_TYPE, CREATED_DATETIME)"
				+ " values (1103, 'ARCHITECTURE', '2020-01-03 00:00:00')");
		DecisionWriteView raised = this.write.raise(1103L, "Which queue?", DecisionActor.person(OWNER));
		assertThat(raised.issueNumber()).isEqualTo(1);
	}

	@Test
	void theNextIssueOfTheSamePostGoesOnFromTheHighest() {
		DecisionActor person = DecisionActor.person(OWNER);
		assertThat(this.write.raise(PLAN, "Which cache?", person).issueNumber()).isEqualTo(2);
		assertThat(this.write.raise(PLAN, "Which lock?", person).issueNumber()).isEqualTo(3);
	}

}
