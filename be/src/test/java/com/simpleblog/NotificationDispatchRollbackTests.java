package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.util.concurrent.atomic.AtomicInteger;

import com.simpleblog.dto.ChangeActor;
import com.simpleblog.dto.ChangeEvent.CommentPosted;
import com.simpleblog.entity.AuthorKind;
import com.simpleblog.service.CircleChangeProcessor;
import com.simpleblog.service.CommentChangeProcessor;
import com.simpleblog.service.DecisionChangeProcessor;
import com.simpleblog.service.NotificationDispatcher;
import com.simpleblog.service.PostChangeProcessor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * A processor that fails inside a transaction it shares with the dispatcher marks that transaction rollback-only. The dispatcher must
 * keep it from leaving {@code onChange}, and the next change must still be written. The outer transaction here stands for the
 * {@code @Transactional} proxy that wrapped the method before the fix; without it, the test would not reproduce the rollback.
 */
@SpringBootTest
class NotificationDispatchRollbackTests {

	private static final ChangeActor ACTOR = new ChangeActor(103, AuthorKind.USER);

	@Autowired
	private PlatformTransactionManager transactions;

	@Test
	void aFailingProcessorDoesNotLeaveTheDispatcherAndTheNextChangeIsProcessed() {
		CommentChangeProcessor comments = mock(CommentChangeProcessor.class);
		AtomicInteger calls = new AtomicInteger();
		doAnswer((invocation) -> {
			if (calls.incrementAndGet() == 1) {
				new TransactionTemplate(this.transactions).executeWithoutResult((status) -> {
					throw new IllegalStateException("boom");
				});
			}
			return null;
		}).when(comments).process(any());
		NotificationDispatcher dispatcher = new NotificationDispatcher(mock(PostChangeProcessor.class), comments,
				mock(DecisionChangeProcessor.class), mock(CircleChangeProcessor.class), this.transactions);
		CommentPosted first = new CommentPosted(77, 1, ACTOR);
		CommentPosted second = new CommentPosted(77, 2, ACTOR);
		assertThatCode(() -> new TransactionTemplate(this.transactions)
			.executeWithoutResult((status) -> dispatcher.onChange(first))).doesNotThrowAnyException();
		assertThatCode(() -> new TransactionTemplate(this.transactions)
			.executeWithoutResult((status) -> dispatcher.onChange(second))).doesNotThrowAnyException();
		verify(comments).process(first);
		verify(comments).process(second);
	}

}
