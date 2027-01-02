package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import java.util.ArrayList;
import java.util.List;

import com.simpleblog.dto.ChangeEvent;
import com.simpleblog.dto.ChangeEvent.CircleInvited;
import com.simpleblog.dto.ChangeEvent.CircleMemberJoined;
import com.simpleblog.dto.ChangeEvent.CommentPosted;
import com.simpleblog.dto.ChangeEvent.CirclePostShared;
import com.simpleblog.dto.ChangeEvent.DecisionChanged;
import com.simpleblog.dto.ChangeEvent.PostBodyChanged;
import com.simpleblog.service.ChangeProcessor;
import com.simpleblog.service.NotificationDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * The dispatcher finds one processor for every event of the sealed interface, and fails when one is missing or doubled. No Spring
 * context: the check is in the constructor.
 */
class NotificationDispatcherWiringTests {

	private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);

	@Test
	void anEventWithoutAProcessorFailsAtConstruction() {
		List<ChangeProcessor<?>> processors = everyEvent();
		processors.removeIf((processor) -> processor.eventType() == CirclePostShared.class);
		assertThatThrownBy(() -> new NotificationDispatcher(processors, this.transactions))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("CirclePostShared");
	}

	@Test
	void twoProcessorsForOneEventFailAtConstruction() {
		List<ChangeProcessor<?>> processors = everyEvent();
		processors.add(processorOf(PostBodyChanged.class));
		assertThatThrownBy(() -> new NotificationDispatcher(processors, this.transactions))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("Two processors take PostBodyChanged");
	}

	private static List<ChangeProcessor<?>> everyEvent() {
		List<ChangeProcessor<?>> processors = new ArrayList<>();
		processors.add(processorOf(PostBodyChanged.class));
		processors.add(processorOf(CommentPosted.class));
		processors.add(processorOf(DecisionChanged.class));
		processors.add(processorOf(CircleInvited.class));
		processors.add(processorOf(CircleMemberJoined.class));
		processors.add(processorOf(CirclePostShared.class));
		return processors;
	}

	private static <E extends ChangeEvent> ChangeProcessor<E> processorOf(Class<E> type) {
		return new ChangeProcessor<>() {
			@Override
			public Class<E> eventType() {
				return type;
			}

			@Override
			public void process(E event) {
			}
		};
	}

}
