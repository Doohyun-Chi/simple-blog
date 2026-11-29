package com.simpleblog.component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import com.simpleblog.dto.QueuedSocialRequest;
import com.simpleblog.dto.SocialRequest;

/**
 * The like queue in memory, for tests and for a server without a queue URL. A request taken and not deleted goes back to the
 * queue the next time requests are taken, with its count of hand-outs raised. Everything is lost when the server stops.
 */
public class InMemorySocialQueue implements SocialQueue {

	private static final int BATCH = 10;

	private final BlockingQueue<QueuedSocialRequest> waiting = new LinkedBlockingQueue<>();

	private final Map<String, QueuedSocialRequest> taken = new LinkedHashMap<>();

	private final long waitMillis;

	/** {@code waitMillis} is how long {@link #receive()} waits for a first request when there is none. */
	public InMemorySocialQueue(long waitMillis) {
		this.waitMillis = waitMillis;
	}

	@Override
	public void send(SocialRequest request) {
		this.waiting.add(new QueuedSocialRequest(request, UUID.randomUUID().toString(), 0));
	}

	@Override
	public List<QueuedSocialRequest> receive() {
		returnTaken();
		List<QueuedSocialRequest> received = new ArrayList<>();
		try {
			QueuedSocialRequest first = this.waiting.poll(this.waitMillis, TimeUnit.MILLISECONDS);
			if (first != null) {
				received.add(first);
				this.waiting.drainTo(received, BATCH - 1);
			}
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
		}
		return received.stream().map(this::handOut).toList();
	}

	@Override
	public synchronized void delete(List<QueuedSocialRequest> requests) {
		requests.forEach((request) -> this.taken.remove(request.handle()));
	}

	private synchronized QueuedSocialRequest handOut(QueuedSocialRequest request) {
		QueuedSocialRequest out = new QueuedSocialRequest(request.request(), request.handle(), request.receiveCount() + 1);
		this.taken.put(out.handle(), out);
		return out;
	}

	private synchronized void returnTaken() {
		this.waiting.addAll(this.taken.values());
		this.taken.clear();
	}

}
