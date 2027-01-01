package com.simpleblog.repository;

import java.time.LocalDateTime;
import java.util.List;

import com.simpleblog.entity.WorklogEntry;
import com.simpleblog.dto.WorklogEntryCount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** The intervals of the worklogs. A row is never changed or removed. */
public interface WorklogEntryRepository extends JpaRepository<WorklogEntry, Long> {

	/** The timeline of a worklog: by start, then id. */
	List<WorklogEntry> findByWorklogIdOrderByStartedDatetimeAscIdAsc(long worklogId);

	/** Whether an AGENT entry of the same session overlaps the given interval; touching ends do not overlap. */
	@Query("select count(e) > 0 from WorklogEntry e where e.worklogId = :worklogId"
			+ " and e.kind = com.simpleblog.entity.WorklogEntryKind.AGENT and e.sessionId = :sessionId"
			+ " and e.startedDatetime < :end and e.endedDatetime > :start")
	boolean existsAgentOverlapping(long worklogId, String sessionId, LocalDateTime start, LocalDateTime end);

	/** The number of entries of each worklog of a post, one row per worklog that has any. */
	@Query("select new com.simpleblog.dto.WorklogEntryCount(e.worklogId, count(e)) from WorklogEntry e, Worklog w"
			+ " where e.worklogId = w.id and w.postId = :postId group by e.worklogId")
	List<WorklogEntryCount> countsOfPost(long postId);

}
