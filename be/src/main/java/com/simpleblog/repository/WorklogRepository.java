package com.simpleblog.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import com.simpleblog.entity.Worklog;
import com.simpleblog.entity.WorklogStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** The worklogs of the architecture documents. A row is changed only by its completion. */
public interface WorklogRepository extends JpaRepository<Worklog, Long> {

	/** The newest first, as the list of a post answers them. */
	List<Worklog> findByPostIdOrderByCreatedDatetimeDescIdDesc(long postId);

	/** The OPEN worklog of a post, if it has one. */
	Optional<Worklog> findFirstByPostIdAndStatusOrderByIdAsc(long postId, WorklogStatus status);

	/** The worklog locked for the rest of the transaction; taken after the post lock. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select w from Worklog w where w.id = :id")
	Optional<Worklog> lockedById(long id);

	/** The post of a worklog, read as a plain id before the locks: the id of a post never changes. */
	@Query("select w.postId from Worklog w where w.id = :id")
	Optional<Long> postIdOfWorklog(long id);

	long countByPostIdAndStatus(long postId, WorklogStatus status);

}
