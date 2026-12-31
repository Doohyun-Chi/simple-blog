package com.simpleblog.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.simpleblog.dto.PostSummary;
import com.simpleblog.entity.CirclePost;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface CirclePostRepository extends JpaRepository<CirclePost, Long> {

	boolean existsByCircleIdAndPostId(Long circleId, Long postId);

	long countByPostId(Long postId);

	/** The circles the post is listed in, for the audit log of a change to the post. */
	@Query("select cp.circleId from CirclePost cp where cp.postId = :postId order by cp.circleId")
	List<Long> listCircleIdsOf(Long postId);

	/** The links of a post to its circles, each with the co-editing setting of its circle at the time it was listed. */
	List<CirclePost> findByPostId(Long postId);

	/** The earliest time the post was listed in a circle: only comments made after it are shown (architecture-for-circle, comments). */
	@Query("select min(l.listedDatetime) from CirclePost l where l.postId = :postId")
	Optional<LocalDateTime> listedSinceOf(Long postId);

	Optional<CirclePost> findByCircleIdAndPostId(Long circleId, Long postId);

	/** The circles a post is listed in. */
	@Query("select cp.circleId from CirclePost cp where cp.postId = :postId")
	List<Long> listOfCircleIdsOf(Long postId);

	/** Removes the link of the post to the circle; the post itself stays. Answers the number of links removed, 0 or 1. */
	@Modifying(flushAutomatically = true)
	@Query("delete from CirclePost cp where cp.circleId = :circleId and cp.postId = :postId")
	int deleteLinkOf(Long circleId, Long postId);

	/**
	 * The published and the private posts listed in the circle, and the requester's own drafts, newest first as the main list orders
	 * them. Another author's draft is never listed, so it is left out even when a link to it remains.
	 */
	@Query("""
			select new com.simpleblog.dto.PostSummary(p.id, p.title, p.slug, p.status, p.createdAt, p.publishedAt, p.authorNick)
			from CirclePost cp, Post p
			where cp.postId = p.id and cp.circleId = :circleId
			  and (p.status in (com.simpleblog.entity.PostStatus.PUBLISH, com.simpleblog.entity.PostStatus.PRIVATE)
			       or (p.status = com.simpleblog.entity.PostStatus.DRAFT and p.authorId = :viewerId))
			order by coalesce(p.publishedAt, p.createdAt) desc, p.id desc""")
	List<PostSummary> listOfCirclePosts(Long circleId, Long viewerId, Pageable pageable);

	/**
	 * The same posts as {@link #listOfCirclePosts} with the thumbnail and the excerpt the post processing kept, for the card view.
	 * The thumbnail is the source as stored, not yet absolute.
	 */
	@Query("""
			select new com.simpleblog.dto.PostSummary(p.id, p.title, p.slug, p.status, p.createdAt, p.publishedAt, p.authorNick,
			  p.thumbnailUrl, p.postSummary)
			from CirclePost cp, Post p
			where cp.postId = p.id and cp.circleId = :circleId
			  and (p.status in (com.simpleblog.entity.PostStatus.PUBLISH, com.simpleblog.entity.PostStatus.PRIVATE)
			       or (p.status = com.simpleblog.entity.PostStatus.DRAFT and p.authorId = :viewerId))
			order by coalesce(p.publishedAt, p.createdAt) desc, p.id desc""")
	List<PostSummary> listOfCircleCards(Long circleId, Long viewerId, Pageable pageable);

	/**
	 * The posts listed in the circle that have at least one like, most liked first, then the shown date, then the id: the card data
	 * of each, without the likes of the requester, which the service adds.
	 */
	@Query("""
			select new com.simpleblog.dto.PostSummary(p.id, p.title, p.slug, p.status, p.createdAt, p.publishedAt, p.authorNick,
			  p.thumbnailUrl, p.postSummary)
			from CirclePost cp, Post p, PostSocialStat s
			where cp.postId = p.id and s.postId = p.id and cp.circleId = :circleId
			  and p.status in (com.simpleblog.entity.PostStatus.PUBLISH, com.simpleblog.entity.PostStatus.PRIVATE)
			  and s.socialCount >= 1
			order by s.socialCount desc, coalesce(p.publishedAt, p.createdAt) desc, p.id desc""")
	List<PostSummary> listOfCircleHighlightCards(Long circleId, Pageable pageable);

}
