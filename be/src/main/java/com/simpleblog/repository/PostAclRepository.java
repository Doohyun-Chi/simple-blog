package com.simpleblog.repository;

import com.simpleblog.entity.PostAcl;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** The per-post grants of the circles. Only removal is here: a member who leaves or is removed loses the grants of the circle. */
public interface PostAclRepository extends Repository<PostAcl, Long> {

	/** Deletes the grants that the user has in this circle on any post; the posts and their history stay. */
	@Modifying
	@Query("delete from PostAcl a where a.circleId = :circleId and a.userId = :userId")
	void deleteOfMember(long circleId, long userId);

}
