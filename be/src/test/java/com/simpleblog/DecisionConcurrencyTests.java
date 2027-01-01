package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.Set;
import java.util.stream.Collectors;

import com.simpleblog.entity.DecisionActor;
import com.simpleblog.entity.DecisionStatus;
import com.simpleblog.dto.DecisionWriteView;
import com.simpleblog.exception.DecisionConflictException;
import com.simpleblog.service.DecisionWriteService;
import com.simpleblog.service.DecisionWriteService.StatusChange;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;

/**
 * Two approvals of one PENDING decision at the same time, each in its own transaction, against H2. Exactly one may pass: the second waits
 * for the post lock, then reads the committed DECIDED status and is refused. This runs with H2's default READ COMMITTED, so it shows
 * that the lock serialises the writes; it does not show MySQL's REPEATABLE READ behaviour, which the production code avoids by reading
 * its state only after the lock. The data is committed here, so it is removed after the test.
 */
@SpringBootTest
@Sql(statements = DecisionFixtures.SQL)
@Sql(statements = DecisionFixtures.CLEAN, executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
class DecisionConcurrencyTests {

	@Autowired
	private DecisionWriteService write;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void twoIssuesRaisedAtOnceInOnePostGetTwoNumbers() throws Exception {
		ExecutorService pool = Executors.newFixedThreadPool(2);
		CountDownLatch start = new CountDownLatch(1);
		List<Future<DecisionWriteView>> results = new ArrayList<>();
		for (int index = 0; index < 2; index++) {
			Callable<DecisionWriteView> raise = () -> {
				start.await();
				return this.write.raise(1101L, "Raised at once?", DecisionActor.person(1L));
			};
			results.add(pool.submit(raise));
		}
		start.countDown();
		Set<Integer> numbers = results.stream().map(DecisionConcurrencyTests::await).map(DecisionWriteView::issueNumber)
			.collect(Collectors.toSet());
		pool.shutdown();
		assertThat(numbers).containsExactlyInAnyOrder(2, 3);
	}

	private static DecisionWriteView await(Future<DecisionWriteView> result) {
		try {
			return result.get();
		}
		catch (InterruptedException | java.util.concurrent.ExecutionException ex) {
			throw new IllegalStateException(ex);
		}
	}

	@Test
	void twoApprovalsAtOnceLetOneThroughAndRefuseTheOther() throws Exception {
		ExecutorService pool = Executors.newFixedThreadPool(2);
		CountDownLatch start = new CountDownLatch(1);
		List<Future<Object>> results = new ArrayList<>();
		for (int index = 0; index < 2; index++) {
			Callable<Object> approve = () -> {
				start.await();
				return this.write.changeStatus(1101L, 9001L, 9001L, StatusChange.of("PENDING", "DECIDED", null),
						DecisionActor.console(1L, "architect"));
			};
			results.add(pool.submit(approve));
		}
		start.countDown();
		int passed = 0;
		int refused = 0;
		for (Future<Object> result : results) {
			try {
				result.get();
				passed++;
			}
			catch (java.util.concurrent.ExecutionException ex) {
				assertThat(ex.getCause()).isInstanceOf(DecisionConflictException.class);
				refused++;
			}
		}
		pool.shutdown();
		assertThat(passed).isEqualTo(1);
		assertThat(refused).isEqualTo(1);
		assertThat(this.jdbcTemplate.queryForObject("select status from tb_decision where id = 9001", String.class))
			.isEqualTo(DecisionStatus.DECIDED.code());
	}

}
