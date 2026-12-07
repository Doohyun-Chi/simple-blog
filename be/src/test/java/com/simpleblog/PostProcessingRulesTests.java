package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.simpleblog.component.CacheRefresh;
import com.simpleblog.component.PostExcerpt;
import com.simpleblog.dto.PostContent;
import com.simpleblog.dto.PostProcessed;
import com.simpleblog.dto.PostSaved;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.service.PostBackfill;
import com.simpleblog.service.PostConsumer;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

/** The update that keeps the processed columns, what the consumer does with its result, and what the migration queues. */
@SpringBootTest
@Transactional
@Sql(statements = """
		insert into tb_post (ID, TITLE, CONTENT, SLUG, TYPE, STATUS, AUTHOR_ID, CREATED_DATETIME, MODIFIED_DATETIME, VERSION) values
		(2001, 'Post', 'a', 'a', 'post', 'publish', 1, '2026-11-05 00:45:11', '2026-11-05 00:45:11', 4),
		(2002, 'Page', 'b', 'b', 'page', 'publish', 1, '2026-11-05 00:45:11', '2026-11-05 00:45:11', 0),
		(2003, 'Template', 'c', 'c', 'template', 'draft', 1, '2026-11-05 00:45:11', '2026-11-05 00:45:11', 0);
		""")
class PostProcessingRulesTests {

	private final PostExcerpt excerpt = new PostExcerpt();

	private final ApplicationEventPublisher published = mock(ApplicationEventPublisher.class);

	@Autowired
	private PostRepository postRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private String summaryOf(long id) {
		return this.jdbcTemplate.queryForObject("select POST_SUMMARY from tb_post where ID = ?", String.class, id);
	}

	@Test
	void updatesTheRowOfTheVersionItReadAndNotTheVersion() {
		assertThat(this.postRepository.updateProcessed(2001L, 4L, "/a.png", "summary")).isOne();
		assertThat(summaryOf(2001)).isEqualTo("summary");
		assertThat(this.jdbcTemplate.queryForObject("select VERSION from tb_post where ID = 2001", Long.class)).isEqualTo(4L);
	}

	@Test
	void writesNothingWhenASaveCameInBetween() {
		assertThat(this.postRepository.updateProcessed(2001L, 3L, "/a.png", "stale")).isZero();
		assertThat(summaryOf(2001)).isNull();
	}

	@Test
	void readsTheContentAndTheVersion() {
		assertThat(this.postRepository.contentOf(2001L)).contains(new PostContent("a", 4L));
		assertThat(this.postRepository.contentOf(9999L)).isEmpty();
	}

	@Test
	void dropsTheListAndHighlightCachesOnlyWhenARowWasUpdated() {
		PostRepository repository = mock(PostRepository.class);
		CacheRefresh cacheRefresh = mock(CacheRefresh.class);
		PostConsumer consumer = new PostConsumer(repository, this.excerpt, cacheRefresh, this.published);
		when(repository.contentOf(1L)).thenReturn(Optional.of(new PostContent("Hi ![p](/p.png)", 2L)));
		when(repository.updateProcessed(1L, 2L, "/p.png", "Hi")).thenReturn(0);
		consumer.process(new PostSaved(1L));
		verify(cacheRefresh, never()).afterPostProcessed();
		when(repository.updateProcessed(1L, 2L, "/p.png", "Hi")).thenReturn(1);
		consumer.process(new PostSaved(1L));
		verify(cacheRefresh).afterPostProcessed();
	}

	@Test
	void doesNothingForAPostDeletedSince() {
		PostRepository repository = mock(PostRepository.class);
		when(repository.contentOf(1L)).thenReturn(Optional.empty());
		new PostConsumer(repository, this.excerpt, mock(CacheRefresh.class), this.published).process(new PostSaved(1L));
		verify(repository, never()).updateProcessed(anyLong(), anyLong(), any(), any());
	}

	@Test
	void logsAFailureAndGoesOn() {
		PostRepository repository = mock(PostRepository.class);
		when(repository.contentOf(1L)).thenThrow(new IllegalStateException("database down"));
		PostConsumer consumer = new PostConsumer(repository, this.excerpt, mock(CacheRefresh.class), this.published);
		assertThatCode(() -> consumer.process(new PostSaved(1L))).doesNotThrowAnyException();
		verify(repository).contentOf(1L);
		verify(this.published).publishEvent(new PostProcessed(1L, true));
	}

	@Test
	void announcesEachPostItTookOffTheQueue() {
		PostRepository repository = mock(PostRepository.class);
		when(repository.contentOf(1L)).thenReturn(Optional.empty());
		new PostConsumer(repository, this.excerpt, mock(CacheRefresh.class), this.published).process(new PostSaved(1L));
		verify(this.published).publishEvent(new PostProcessed(1L, false));
	}

	@Test
	void logsOnceWhenTheLastQueuedPostIsProcessed() {
		Logger backfillLog = (Logger) LoggerFactory.getLogger(PostBackfill.class);
		ListAppender<ILoggingEvent> logs = new ListAppender<>();
		logs.start();
		backfillLog.addAppender(logs);
		try {
			PostBackfill backfill = new PostBackfill(this.postRepository, mock(ApplicationEventPublisher.class), true);
			backfill.queueAllWhenEnforced();
			backfill.countDone(new PostProcessed(9999L, true));
			backfill.countDone(new PostProcessed(2001L, false));
			assertThat(doneMessages(logs)).isEmpty();
			backfill.countDone(new PostProcessed(2002L, true));
			assertThat(doneMessages(logs)).isEmpty();
			backfill.countDone(new PostProcessed(2003L, false));
			assertThat(doneMessages(logs)).containsExactly(
					"The post migration is done: 3 posts, pages and templates processed, 1 failed; see the warnings above for those");
		}
		finally {
			backfillLog.detachAppender(logs);
		}
	}

	private static List<String> doneMessages(ListAppender<ILoggingEvent> logs) {
		return logs.list.stream().map(ILoggingEvent::getFormattedMessage).filter((message) -> message.contains("migration is done")).toList();
	}

	@Test
	void queuesEveryPostPageAndTemplateWhenTheMigrationIsEnforced() {
		ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
		new PostBackfill(this.postRepository, events, true).queueAllWhenEnforced();
		verify(events).publishEvent(new PostSaved(2001L));
		verify(events).publishEvent(new PostSaved(2002L));
		verify(events).publishEvent(new PostSaved(2003L));
	}

	@Test
	void queuesNothingWhenTheMigrationIsNotEnforced() {
		ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
		new PostBackfill(this.postRepository, events, false).queueAllWhenEnforced();
		verifyNoInteractions(events);
	}

}
