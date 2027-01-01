package com.simpleblog.repository;

import java.util.Collection;
import java.util.List;

import com.simpleblog.entity.DecisionEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** The history of issues and decisions, see {@link DecisionEvent}. An event is never changed or removed. */
public interface DecisionEventRepository extends JpaRepository<DecisionEvent, Long> {

	/** The events of these issues, oldest first. */
	List<DecisionEvent> findByIssueIdInOrderByIdAsc(Collection<Long> issueIds);

	/** The events of the post with an id above {@code after}, oldest first. */
	@Query("select e from DecisionEvent e where e.issueId in (select i.id from DecisionIssue i where i.postId = :postId)"
			+ " and e.id > :after order by e.id")
	List<DecisionEvent> listAfterOfPost(Long postId, long after);

	/** The events of the decisions of a post that carry a stored status, in id order: the waiting times are read from them. */
	@Query("select e from DecisionEvent e where e.issueId in (select i.id from DecisionIssue i where i.postId = :postId)"
			+ " and e.decisionId is not null and e.status is not null order by e.id")
	List<DecisionEvent> listStatusedOfPost(long postId);

	/** The highest event id of the post, 0 when it has none. */
	@Query("select coalesce(max(e.id), 0) from DecisionEvent e where e.issueId in (select i.id from DecisionIssue i where i.postId = :postId)")
	long lastIdOfPost(Long postId);

}
