package com.simpleblog.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.simpleblog.config.AsyncConfig;
import com.simpleblog.dto.ChangeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Takes a change after its transaction committed, on the single notification thread, and hands it to the processor of its kind
 * (architecture-for-notification, #8). A rolled-back change is never taken. A failure is logged with the kind of the change only, and
 * the change stays saved: it is the change that counts, not its notification.
 */
@Service
public class NotificationDispatcher {

	private static final Logger log = LoggerFactory.getLogger(NotificationDispatcher.class);

	private final Map<Class<?>, ChangeProcessor<?>> processors;

	private final TransactionTemplate transaction;

	public NotificationDispatcher(List<ChangeProcessor<?>> processors, PlatformTransactionManager transactions) {
		this.processors = byEventType(processors);
		this.transaction = new TransactionTemplate(transactions);
		this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
	}

	@Async(AsyncConfig.NOTIFICATION_EXECUTOR)
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
	public void onChange(ChangeEvent event) {
		try {
			this.transaction.executeWithoutResult((status) -> route(event));
		}
		catch (RuntimeException ex) {
			log.warn("A notification for a {} was not written; the change is kept ({})", event.getClass().getSimpleName(),
					ex.getClass().getName());
		}
	}

	private void route(ChangeEvent event) {
		deliver(this.processors.get(event.getClass()), event);
	}

	/** The key is the event's own class, so the event is of the processor's type. */
	private static <E extends ChangeEvent> void deliver(ChangeProcessor<E> processor, ChangeEvent event) {
		processor.process(processor.eventType().cast(event));
	}

	/** The sealed interface lists the events: one processor for each, checked here so that a gap fails at startup, not at runtime. */
	private static Map<Class<?>, ChangeProcessor<?>> byEventType(List<ChangeProcessor<?>> processors) {
		Map<Class<?>, ChangeProcessor<?>> byType = new HashMap<>();
		for (ChangeProcessor<?> processor : processors) {
			if (byType.putIfAbsent(processor.eventType(), processor) != null) {
				throw new IllegalStateException("Two processors take " + processor.eventType().getSimpleName());
			}
		}
		for (Class<?> event : ChangeEvent.class.getPermittedSubclasses()) {
			if (!byType.containsKey(event)) {
				throw new IllegalStateException("No processor takes " + event.getSimpleName());
			}
		}
		return byType;
	}

}
