package com.simpleblog.repository;

import java.util.List;
import java.util.Optional;

import com.simpleblog.entity.PostInlineComment;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** The inline comments of circle posts, see {@link PostInlineComment}. */
public interface PostInlineCommentRepository extends Repository<PostInlineComment, Long> {

	PostInlineComment save(PostInlineComment comment);

	Optional<PostInlineComment> findById(Long id);

	/** The comment that has this anchor key, the key of its comment link. */
	Optional<PostInlineComment> findByAnchorKey(String anchorKey);

	/** The comment with this id when it is on this post. */
	Optional<PostInlineComment> findByIdAndPostId(Long id, Long postId);

	/** Every comment of the post, roots and replies, oldest first. */
	@Query("select c from PostInlineComment c where c.postId = :postId order by c.createdAt, c.id")
	List<PostInlineComment> listOfCommentsOf(Long postId);

}
