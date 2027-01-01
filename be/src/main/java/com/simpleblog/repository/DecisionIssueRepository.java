package com.simpleblog.repository;

import java.util.List;
import java.util.Optional;

import com.simpleblog.entity.DecisionIssue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** The questions of architecture documents, see {@link DecisionIssue}. An issue is never removed. */
public interface DecisionIssueRepository extends JpaRepository<DecisionIssue, Long> {

	/** The issues of a post in the order they were raised. */
	List<DecisionIssue> findByPostIdOrderByIdAsc(Long postId);

	/** The post of an issue, read as a plain id: the id of a post never changes, so it is safe to read before the locks. */
	@Query("select i.postId from DecisionIssue i where i.id = :issueId")
	Optional<Long> postIdOfIssue(long issueId);

	/** The highest issue number of a post, 0 when it has none. Read under the post lock, so the next number is not taken twice. */
	@Query("select coalesce(max(i.number), 0) from DecisionIssue i where i.postId = :postId")
	int highestNumberOf(@Param("postId") long postId);

	/** The issue with this id when it is on this post. */
	Optional<DecisionIssue> findByIdAndPostId(Long id, Long postId);

}
