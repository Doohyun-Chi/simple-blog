package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.time.LocalDateTime;

import com.simpleblog.dto.WorkRecordInput;
import com.simpleblog.dto.WorkRecordedView;
import com.simpleblog.dto.WorkUsageInput;
import com.simpleblog.dto.WorklogOpenedView;
import com.simpleblog.entity.DecisionActor;
import com.simpleblog.entity.WorklogEntryKind;
import com.simpleblog.entity.WorklogStage;
import com.simpleblog.service.WorklogWriteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;

/**
 * Worklog writes at the same time, against H2 with committed data: two openings make one worklog, two identical AGENT records make one,
 * and a record meets a completion so that a record is kept exactly when it came before the completion. The rows are removed after each
 * test.
 */
@SpringBootTest
@Sql(statements = DecisionFixtures.SQL)
@Sql(statements = WorklogConcurrencyTests.CLEAN, executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(statements = DecisionFixtures.CLEAN, executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
class WorklogConcurrencyTests {

	static final String CLEAN = """
			delete from tb_worklog_ref where entry_id in (select id from tb_worklog_entry where worklog_id in
			(select id from tb_worklog where post_id = 1101));
			delete from tb_worklog_usage where entry_id in (select id from tb_worklog_entry where worklog_id in
			(select id from tb_worklog where post_id = 1101));
			delete from tb_worklog_entry where worklog_id in (select id from tb_worklog where post_id = 1101);
			delete from tb_worklog where post_id = 1101;
			""";

	private static final DecisionActor AGENT = DecisionActor.agent(1L, "architect");

	@Autowired
	private WorklogWriteService write;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void twoOpeningsAtOnceMakeOneWorklog() throws Exception {
		List<Object> results = runTogether(List.of(opening(), opening()));
		assertThat(results).allMatch(WorklogOpenedView.class::isInstance);
		assertThat(results.stream().filter((result) -> ((WorklogOpenedView) result).created()).count()).isEqualTo(1);
		assertThat(this.jdbcTemplate.queryForObject("select count(*) from tb_worklog where post_id = 1101", Long.class)).isEqualTo(1L);
	}

	@Test
	void twoIdenticalAgentRecordsAtOnceLetOneThrough() throws Exception {
		long worklogId = openWorklog();
		List<Object> results = runTogether(List.of(record(worklogId, "s1"), record(worklogId, "s1")));
		assertThat(results.stream().filter(WorkRecordedView.class::isInstance).count()).isEqualTo(1);
		assertThat(results.stream().filter(Throwable.class::isInstance).map((result) -> ((Throwable) result).getMessage()))
			.containsExactly("an AGENT entry of this session overlaps the interval");
	}

	@Test
	void aRecordAndACompletionAtOnceKeepTheRecordExactlyWhenItCameFirst() throws Exception {
		long worklogId = openWorklog();
		Callable<Object> complete = () -> this.write.complete(1101L, worklogId, DecisionActor.person(1L), List.of());
		List<Object> results = runTogether(List.of(complete, record(worklogId, "s2")));
		boolean recorded = results.get(1) instanceof WorkRecordedView;
		Long kept = this.jdbcTemplate.queryForObject("select count(*) from tb_worklog_entry where worklog_id = ?"
				+ " and session_id = 's2'", Long.class, worklogId);
		assertThat(kept).isEqualTo(recorded ? 1L : 0L);
		assertThat(this.jdbcTemplate.queryForObject("select status from tb_worklog where id = ?", String.class, worklogId))
			.isEqualTo("COMPLETED");
	}

	private long openWorklog() {
		return ((WorklogOpenedView) this.write.open(1101L, "Design", AGENT)).worklogId();
	}

	private Callable<Object> opening() {
		return () -> this.write.open(1101L, "Design", AGENT);
	}

	private Callable<Object> record(long worklogId, String session) {
		WorkRecordInput input = new WorkRecordInput(WorklogEntryKind.AGENT, WorklogStage.BE, "did it", "architect",
				LocalDateTime.parse("2026-06-01T09:00:00"), LocalDateTime.parse("2026-06-01T09:10:00"), session, 300L,
				List.of(new WorkUsageInput("m", 1, 1, 0, 0, 1)), null);
		return () -> this.write.recordWork(1101L, worklogId, input, AGENT);
	}

	/** Runs the calls at the same moment; each result is the value, or the exception it ended with. */
	private static List<Object> runTogether(List<Callable<Object>> calls) throws Exception {
		ExecutorService pool = Executors.newFixedThreadPool(calls.size());
		CountDownLatch start = new CountDownLatch(1);
		List<Future<Object>> futures = new ArrayList<>();
		for (Callable<Object> call : calls) {
			futures.add(pool.submit(() -> {
				start.await();
				return call.call();
			}));
		}
		start.countDown();
		List<Object> results = new ArrayList<>();
		for (Future<Object> future : futures) {
			try {
				results.add(future.get());
			}
			catch (java.util.concurrent.ExecutionException ex) {
				results.add(ex.getCause());
			}
		}
		pool.shutdown();
		return results;
	}

}
