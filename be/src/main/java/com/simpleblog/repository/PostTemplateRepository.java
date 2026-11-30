package com.simpleblog.repository;

import java.util.List;
import java.util.Optional;

import com.simpleblog.entity.PostTemplate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** The rows of TB_POST_TEMPLATE, written only with their template's row of TB_POST. */
public interface PostTemplateRepository extends Repository<PostTemplate, Long> {

	PostTemplate save(PostTemplate template);

	Optional<PostTemplate> findById(Long postId);

	void delete(PostTemplate template);

	/** The author's own templates of any status, newest modification first. The pageable only limits the count. */
	@Query("select t from PostTemplate t where t.authorId = :authorId order by t.modifiedAt desc, t.postId desc")
	List<PostTemplate> listOfTemplatesOf(long authorId, Pageable pageable);

	/** The published templates of everyone but this user, newest modification first. The pageable only limits the count. */
	@Query("""
			select t from PostTemplate t
			where t.status = com.simpleblog.entity.PostStatus.PUBLISH and t.authorId <> :userId
			order by t.modifiedAt desc, t.postId desc""")
	List<PostTemplate> listOfPublishedTemplatesExceptOf(long userId, Pageable pageable);

}
