package com.simpleblog.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.simpleblog.component.CircleAccess;
import com.simpleblog.component.CircleAccess.Membership;
import com.simpleblog.dto.AuditLog;
import com.simpleblog.dto.AuditLogList;
import com.simpleblog.dto.AuditLogQuery;
import com.simpleblog.entity.CircleAuditLog;
import com.simpleblog.exception.InvalidAuditLogQueryException;
import com.simpleblog.repository.CircleAuditLogRepository;
import com.simpleblog.repository.OffsetPage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads the audit log of a circle, for its Captain only (architecture-for-circle #114). */
@Service
public class CircleAuditService {

	static final int DEFAULT_LIMIT = 50;

	static final int MIN_LIMIT = 1;

	static final int MAX_LIMIT = 100;

	/** Open ends of the date range: the earliest and the latest time a row can have. */
	private static final LocalDateTime EARLIEST = LocalDateTime.of(1970, 1, 1, 0, 0);

	private static final LocalDateTime LATEST = LocalDateTime.of(9999, 12, 31, 0, 0);

	private final CircleAccess access;

	private final CircleAuditLogRepository logRepository;

	public CircleAuditService(CircleAccess access, CircleAuditLogRepository logRepository) {
		this.access = access;
		this.logRepository = logRepository;
	}

	/** The rows of the circle that match the query, newest first. A non-member is 404, a member who is not a Captain is 403. */
	@Transactional(readOnly = true)
	public AuditLogList listOfAuditLogs(String slug, long userId, AuditLogQuery query) {
		validate(query);
		Membership membership = this.access.membershipOf(slug, userId);
		CircleAccess.requireCaptain(membership);
		int limit = query.limit() == null ? DEFAULT_LIMIT : query.limit();
		List<CircleAuditLog> rows = this.logRepository.listOfCircleAuditLogs(membership.circle().id(), fromOf(query.from()),
				toExclusiveOf(query.to()), query.action(), new OffsetPage(query.offset(), limit));
		return new AuditLogList(rows.stream().map(AuditLog::of).toList());
	}

	private static void validate(AuditLogQuery query) {
		if (query.from() != null && query.to() != null && query.from().isAfter(query.to())) {
			throw new InvalidAuditLogQueryException("from must not be later than to");
		}
		if (query.limit() != null && (query.limit() < MIN_LIMIT || query.limit() > MAX_LIMIT)) {
			throw new InvalidAuditLogQueryException("limit must be from " + MIN_LIMIT + " to " + MAX_LIMIT);
		}
		if (query.offset() < 0) {
			throw new InvalidAuditLogQueryException("offset must not be negative");
		}
	}

	private static LocalDateTime fromOf(LocalDate from) {
		return from == null ? EARLIEST : from.atStartOfDay();
	}

	/** The day after {@code to}, so that {@code to} itself is included. */
	private static LocalDateTime toExclusiveOf(LocalDate to) {
		return to == null ? LATEST : to.plusDays(1).atStartOfDay();
	}

}
