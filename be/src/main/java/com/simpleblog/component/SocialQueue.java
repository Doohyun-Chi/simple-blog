package com.simpleblog.component;

import java.util.List;

import com.simpleblog.dto.QueuedSocialRequest;
import com.simpleblog.dto.SocialRequest;

/**
 * The queue that puts like requests in one line, so that one consumer applies them one at a time. Implementations hide the
 * queue service: SQS ({@link SqsSocialQueue}) or a queue in memory ({@link InMemorySocialQueue}). A request taken and not
 * deleted is handed out again later, as SQS does once its visibility timeout ends.
 */
public interface SocialQueue {

	/** Puts the request at the end of the queue. */
	void send(SocialRequest request);

	/** Takes up to ten requests, waiting a while when there is none; an empty list when none came. */
	List<QueuedSocialRequest> receive();

	/** Removes requests taken by {@link #receive()} for good, so they are not handed out again. */
	void delete(List<QueuedSocialRequest> requests);

}
