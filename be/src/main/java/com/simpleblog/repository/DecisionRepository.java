package com.simpleblog.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.simpleblog.entity.Decision;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** The decisions and opinions of issues, see {@link Decision}. A row is never removed. */
public interface DecisionRepository extends JpaRepository<Decision, Long> {

	/** The rows of these issues, in id order within each issue's thread. */
	List<Decision> findByIssueIdInOrderByIdAsc(Collection<Long> issueIds);

	/** The row with this id when it belongs to this issue. */
	Optional<Decision> findByIdAndIssueId(Long id, Long issueId);

	/** The rows with these ids. */
	List<Decision> findByIdIn(Collection<Long> ids);

	/** The post of the issue of a decision, read as a plain id before the locks. */
	@Query("select i.postId from DecisionIssue i, Decision d where d.issueId = i.id and d.id = :decisionId")
	Optional<Long> postIdOfDecision(long decisionId);

	/** How many decisions of the post wait for a person's approval. */
	@Query("select count(d) from Decision d, DecisionIssue i where d.issueId = i.id and i.postId = :postId"
			+ " and d.status = com.simpleblog.entity.DecisionStatus.PENDING")
	long countPendingOfPost(Long postId);

	/** How many decisions of the post were decided but not yet applied. */
	@Query("select count(d) from Decision d, DecisionIssue i where d.issueId = i.id and i.postId = :postId"
			+ " and d.status = com.simpleblog.entity.DecisionStatus.DECIDED")
	long countDecidedOfPost(Long postId);

}
