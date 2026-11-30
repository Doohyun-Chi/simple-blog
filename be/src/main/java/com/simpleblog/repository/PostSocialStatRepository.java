package com.simpleblog.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.simpleblog.entity.PostSocialStat;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** The like counts of the posts, one row per post from its first like on. */
public interface PostSocialStatRepository extends Repository<PostSocialStat, Long> {

	PostSocialStat save(PostSocialStat stat);

	Optional<PostSocialStat> findByPostId(Long postId);

	/** The counts of these posts; a post never liked has no row and is left out. */
	List<PostSocialStat> findAllByPostIdIn(Collection<Long> postIds);

	/** Adds the delta to the post's count in the database itself; answers 0 when the post has no row yet. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update PostSocialStat s set s.socialCount = s.socialCount + :delta where s.postId = :postId")
	int add(long postId, int delta);

	/** Removes the count of a post that is deleted. */
	@Modifying
	@Query("delete from PostSocialStat s where s.postId = :postId")
	void deleteOfPost(long postId);

}
