package com.simpleblog.repository;

import java.util.List;
import java.util.Optional;

import com.simpleblog.dto.Hashtag;
import com.simpleblog.entity.HashTag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** The tags. A row is never deleted; the count of the posts that carry a tag is changed by the statements below only. */
public interface HashTagRepository extends Repository<HashTag, Long> {

	HashTag saveAndFlush(HashTag tag);

	/** The tag with this key, the lower case of its word. */
	Optional<HashTag> findByTagKey(String tagKey);

	long count();

	/** The tags the published posts carry, the most used first, then by word. Counted from the rows, so drafts and private posts add to no count; the pageable only limits the count. */
	@Query("""
			select new com.simpleblog.dto.Hashtag(t.word, cast(count(r) as Integer)) from HashTagRef r, HashTag t, Post p
			where r.tagId = t.id and r.postId = p.id
			  and p.type = com.simpleblog.entity.PostType.POST and p.status = com.simpleblog.entity.PostStatus.PUBLISH
			group by t.id, t.word
			order by count(r) desc, t.word asc""")
	List<Hashtag> listOfHashtags(Pageable pageable);

	/** Adds one post to the count in the database itself. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update HashTag t set t.refCount = t.refCount + 1 where t.id = :id")
	int increase(long id);

	/** Takes one post off the count in the database itself, and stops at 0. Answers 0 when the count was 0 already. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update HashTag t set t.refCount = t.refCount - 1 where t.id = :id and t.refCount > 0")
	int decrease(long id);

	/** Sets every count to the number of rows of the tag in TB_HASHTAG_REF, 0 for a tag without any. Only the rebuild counts them. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update HashTag t set t.refCount = (select count(r) from HashTagRef r where r.tagId = t.id)")
	int recount();

}
