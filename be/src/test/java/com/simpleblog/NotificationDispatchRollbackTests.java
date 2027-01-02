package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.simpleblog.dto.ChangeActor;
import com.simpleblog.dto.ChangeEvent;
import com.simpleblog.dto.ChangeEvent.CircleInvited;
import com.simpleblog.dto.ChangeEvent.CircleMemberJoined;
import com.simpleblog.dto.ChangeEvent.CommentPosted;
import com.simpleblog.dto.ChangeEvent.CirclePostShared;
import com.simpleblog.dto.ChangeEvent.DecisionChanged;
import com.simpleblog.dto.ChangeEvent.PostBodyChanged;
import com.simpleblog.entity.AuthorKind;
import com.simpleblog.service.ChangeProcessor;
import com.simpleblog.service.NotificationDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * A processor that fails inside a transaction it shares with the dispatcher marks that transaction rollback-only. The dispatcher must
 * keep it from leaving {@code onChange}, and the next change must still be processed. The outer transaction here stands for the
 * {@code @Transactional} proxy that wrapped the method before the fix; without it, the test would not reproduce the rollback.
 */
@SpringBootTest
class NotificationDispatchRollbackTests {

	private static final ChangeActor ACTOR = new ChangeActor(103, AuthorKind.USER);

	@Autowired
	private PlatformTransactionManager transactions;

	@Test
	void aFailingProcessorDoesNotLeaveTheDispatcherAndTheNextChangeIsProcessed() {
		List<CommentPosted> taken = new ArrayList<>();
		ChangeProcessor<CommentPosted> comments = recording(CommentPosted.class, (event) -> {
			taken.add(event);
			if (taken.size() == 1) {
				new TransactionTemplate(this.transactions).executeWithoutResult((status) -> {
					throw new IllegalStateException("boom");
				});
			}
		});
		NotificationDispatcher dispatcher = new NotificationDispatcher(List.<ChangeProcessor<?>>of(comments,
				quiet(PostBodyChanged.class), quiet(DecisionChanged.class), quiet(CircleInvited.class),
				quiet(CircleMemberJoined.class), quiet(CirclePostShared.class)), this.transactions);
		CommentPosted first = new CommentPosted(77, 1, ACTOR);
		CommentPosted second = new CommentPosted(77, 2, ACTOR);
		assertThatCode(() -> new TransactionTemplate(this.transactions)
			.executeWithoutResult((status) -> dispatcher.onChange(first))).doesNotThrowAnyException();
		assertThatCode(() -> new TransactionTemplate(this.transactions)
			.executeWithoutResult((status) -> dispatcher.onChange(second))).doesNotThrowAnyException();
		assertThat(taken).containsExactly(first, second);
	}

	/** A processor of one event that runs the action; the test sees what it was given. */
	private static <E extends ChangeEvent> ChangeProcessor<E> recording(Class<E> type, Consumer<E> action) {
		return new ChangeProcessor<>() {
			@Override
			public Class<E> eventType() {
				return type;
			}

			@Override
			public void process(E event) {
				action.accept(event);
			}
		};
	}

	private static <E extends ChangeEvent> ChangeProcessor<E> quiet(Class<E> type) {
		return recording(type, (event) -> {
		});
	}

}
