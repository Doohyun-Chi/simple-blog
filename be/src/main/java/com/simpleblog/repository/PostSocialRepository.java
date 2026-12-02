package com.simpleblog.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.simpleblog.entity.PostSocial;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** The likes of the users, one row per user and post. */
public interface PostSocialRepository extends Repository<PostSocial, Long> {

	PostSocial save(PostSocial social);

	Optional<PostSocial> findByPostIdAndUserId(Long postId, Long userId);

	/** Which of these posts the user likes: the posts of their valid likes among them. */
	@Query("select s.postId from PostSocial s where s.userId = :userId and s.valid = true and s.postId in :postIds")
	List<Long> listOfLikedPostIds(long userId, Collection<Long> postIds);

	/** Whether a request with this key has been applied: the key of the request last applied to a row. */
	boolean existsByIssuedKey(String issuedKey);

	/** Removes the cancelled likes last asked about before this time (KST); answers how many were removed. */
	@Modifying
	@Query("delete from PostSocial s where s.valid = false and s.requestedAt < :before")
	int deleteCancelledBefore(LocalDateTime before);

	/** Removes the likes of a post that is deleted. */
	@Modifying
	@Query("delete from PostSocial s where s.postId = :postId")
	void deleteOfPost(long postId);

}
