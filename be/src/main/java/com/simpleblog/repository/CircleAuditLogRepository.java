package com.simpleblog.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import com.simpleblog.entity.AuditAction;
import com.simpleblog.entity.CircleAuditLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** The audit rows of circles, see {@link CircleAuditLog}. */
public interface CircleAuditLogRepository extends Repository<CircleAuditLog, Long> {

	CircleAuditLog save(CircleAuditLog row);

	/**
	 * The rows of the circle created from {@code from} on, before {@code toExclusive}, of the action when it is not null; newest
	 * first. The page is taken by the caller.
	 */
	@Query("""
			select l from CircleAuditLog l
			where l.circleId = :circleId and l.createdAt >= :from and l.createdAt < :toExclusive
			  and (:action is null or l.action = :action)
			order by l.createdAt desc, l.id desc""")
	List<CircleAuditLog> listOfCircleAuditLogs(Long circleId, LocalDateTime from, LocalDateTime toExclusive, AuditAction action,
			Pageable pageable);

	/** How many rows of the circle and the post carry one of the actions; the rows are kept, so this is the history. */
	@Query("""
			select count(l) from CircleAuditLog l
			where l.circleId = :circleId and l.postId = :postId and l.action in :actions""")
	long countOfActions(Long circleId, Long postId, Collection<AuditAction> actions);

}
