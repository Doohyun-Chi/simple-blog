package com.simpleblog.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.simpleblog.entity.IntegrationType;
import com.simpleblog.entity.PostIntegration;
import com.simpleblog.entity.PostIntegrationKey;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** The integrations connected to posts and templates. Only {@code PostIntegrations} writes them. */
public interface PostIntegrationRepository extends JpaRepository<PostIntegration, PostIntegrationKey> {

	/** The integrations of one post or template. */
	List<PostIntegration> findByIdPostId(Long postId);

	/** The integrations of several posts or templates, read in one query. */
	List<PostIntegration> findByIdPostIdIn(Collection<Long> postIds);

	/**
	 * The integration of the post with this kind, read with a write lock until the transaction ends: the architecture decisions lock it
	 * after the circles of the post, and a removal of the integration waits for them.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select i from PostIntegration i where i.id.postId = :postId and i.id.integrationType = :type")
	Optional<PostIntegration> lockedOf(Long postId, IntegrationType type);

	/** Removes every integration of the post; the answer is the number of rows removed. */
	@Modifying(flushAutomatically = true)
	@Query("delete from PostIntegration i where i.id.postId = :postId")
	int deleteOfPost(Long postId);

}
