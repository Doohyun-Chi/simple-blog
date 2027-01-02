package com.simpleblog.service;

import com.simpleblog.dto.ChangeEvent;

/**
 * Processes one kind of change after its commit (architecture-for-notification, Event Generation). One implementation per event; the
 * dispatcher finds it by {@link #eventType()}, and fails at startup when an event has none or two.
 */
public interface ChangeProcessor<E extends ChangeEvent> {

	/** The kind of event this processor takes. */
	Class<E> eventType();

	void process(E event);

}
