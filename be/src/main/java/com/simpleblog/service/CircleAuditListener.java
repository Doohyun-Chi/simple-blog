package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.simpleblog.component.McpAuthentication;
import com.simpleblog.dto.AuditEvent;
import com.simpleblog.dto.AuditReadEvent;
import com.simpleblog.entity.AuditAction;
import com.simpleblog.entity.AuditWho;
import com.simpleblog.entity.CircleAuditLog;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.repository.CircleAuditLogRepository;
import com.simpleblog.repository.CirclePostRepository;
import com.simpleblog.repository.PostRepository;
import org.springframework.context.event.EventListener;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Writes the audit rows of {@link AuditEvent}s. A change event is handled synchronously in the transaction of its change, so a row
 * that cannot be written fails the change. The channel and the MCP key tail come from the request that made the change.
 */
@Component
public class CircleAuditListener {

	private final CircleAuditLogRepository logRepository;

	private final CirclePostRepository linkRepository;

	private final PostRepository postRepository;

	private final Clock clock;

	private final TransactionTemplate readTransaction;

	public CircleAuditListener(CircleAuditLogRepository logRepository, CirclePostRepository linkRepository, PostRepository postRepository,
			Clock clock, PlatformTransactionManager transactions) {
		this.logRepository = logRepository;
		this.linkRepository = linkRepository;
		this.postRepository = postRepository;
		this.clock = clock;
		this.readTransaction = new TransactionTemplate(transactions);
		this.readTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
	}

	@EventListener
	public void onChange(AuditEvent event) {
		if (event.circleId() != null || event.postId() == null) {
			write(event, event.circleId());
			return;
		}
		writeAll(event, circleIdsOf(event.postId()));
	}

	/**
	 * A read of a post. The circles are read in the reader's transaction, which sees the links of the post; the row is written in a
	 * transaction of its own, because the reading may be a read-only one.
	 */
	@EventListener
	public void onRead(AuditReadEvent read) {
		List<Long> circleIds = circleIdsOf(read.event().postId());
		if (read.open() && circleIds.isEmpty()) {
			return;
		}
		this.readTransaction.executeWithoutResult((status) -> writeAll(read.event(), circleIds));
	}

	/** The circles a change or a read of the post is recorded for: none for a draft, which is recorded with no circle (#141). */
	private List<Long> circleIdsOf(long postId) {
		boolean draft = this.postRepository.findById(postId).map((post) -> post.status() == PostStatus.DRAFT).orElse(false);
		return draft ? List.of() : this.linkRepository.listCircleIdsOf(postId);
	}

	private void writeAll(AuditEvent event, List<Long> circleIds) {
		if (circleIds.isEmpty()) {
			write(event, null);
		}
		circleIds.forEach((circleId) -> write(event, circleId));
	}

	private void write(AuditEvent event, Long circleId) {
		AuditWho who = whoOf(event.userId());
		this.logRepository.save(CircleAuditLog.of(who, circleId, event.postId(), event.targetId(), event.action(), event.detail(),
				siteNow()));
	}

	private static AuditWho whoOf(long userId) {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication instanceof McpAuthentication mcp) {
			return AuditWho.mcp(userId, mcp.keyTail());
		}
		return AuditWho.web(userId);
	}

	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
