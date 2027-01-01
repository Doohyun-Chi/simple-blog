package com.simpleblog.repository;

import java.util.Collection;
import java.util.List;

import com.simpleblog.entity.PostIntegration;
import com.simpleblog.entity.PostIntegrationKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** The integrations connected to posts and templates. Only {@code PostIntegrations} writes them. */
public interface PostIntegrationRepository extends JpaRepository<PostIntegration, PostIntegrationKey> {

	/** The integrations of one post or template. */
	List<PostIntegration> findByIdPostId(Long postId);

	/** The integrations of several posts or templates, read in one query. */
	List<PostIntegration> findByIdPostIdIn(Collection<Long> postIds);

	/** Removes every integration of the post; the answer is the number of rows removed. */
	@Modifying(flushAutomatically = true)
	@Query("delete from PostIntegration i where i.id.postId = :postId")
	int deleteOfPost(Long postId);

}
