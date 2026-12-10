package com.simpleblog.repository;

import java.util.List;

import com.simpleblog.entity.HashTagRef;
import com.simpleblog.entity.HashTagRefId;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Which post carries which tag. Every statement answers how many rows it changed, so the callers count a tag once per real change. */
public interface HashTagRefRepository extends Repository<HashTagRef, HashTagRefId> {

	/** Adds the row unless it is there already, in one statement; answers 1 when it added it, else 0. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query(value = """
			insert into TB_HASHTAG_REF (TAG_ID, POST_ID)
			select :tagId, :postId from DUAL
			where not exists (select 1 from TB_HASHTAG_REF where TAG_ID = :tagId and POST_ID = :postId)""", nativeQuery = true)
	int insertIfAbsent(long tagId, long postId);

	/** Removes the row; answers 1 when it was there, else 0. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from HashTagRef r where r.tagId = :tagId and r.postId = :postId")
	int deleteOf(long tagId, long postId);

	/** Removes every row, which the rebuild starts with. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from HashTagRef r")
	int deleteEvery();

	/** The tags a post carries according to the rows. */
	@Query("select r.tagId from HashTagRef r where r.postId = :postId")
	List<Long> listOfTagIds(long postId);

}
