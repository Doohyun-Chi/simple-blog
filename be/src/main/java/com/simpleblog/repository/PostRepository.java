package com.simpleblog.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.simpleblog.dto.FeedRow;
import com.simpleblog.dto.PostContent;
import com.simpleblog.dto.PostHashTags;
import com.simpleblog.dto.PostHighlight;
import com.simpleblog.dto.SitemapRow;
import com.simpleblog.dto.PostSummary;
import com.simpleblog.entity.Post;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Extends {@link Repository} rather than JpaRepository on purpose, so the only writes are {@link #save}, {@link #delete} and
 * the update of the two processed columns ({@link #updateProcessed}), and nothing can delete rows in bulk.
 */
public interface PostRepository extends Repository<Post, Long> {

	/**
	 * Published posts, and whatever their status the posts of this viewer (with {@code mine}, the posts of this viewer only), whose
	 * title or content matches the LIKE pattern, newest first: by the publish time, or the creation time of a row never published.
	 * The pattern must be lowercase and escaped with {@code \}; see LikePattern. The pageable only limits the count. With mine
	 * the order is the modification time instead. Selects summaries only, so post content is never loaded; the times are in the
	 * site zone. The likes are added by PostListService.

	 */
	@Query("""
			select new com.simpleblog.dto.PostSummary(p.id, p.title, p.slug, p.status, p.createdAt, p.publishedAt, p.authorNick)
			from Post p
			where p.type = com.simpleblog.entity.PostType.POST
			  and (p.status = com.simpleblog.entity.PostStatus.PUBLISH or p.authorId = :viewerId)
			  and (:mine = false or p.authorId = :viewerId)
			  and (lower(p.title) like :pattern escape '\\' or lower(p.content) like :pattern escape '\\')
			order by case when :mine = true then p.modifiedAt else coalesce(p.publishedAt, p.createdAt) end desc, p.id desc""")
	List<PostSummary> listOfPostsContaining(String pattern, long viewerId, boolean mine, Pageable pageable);

	/**
	 * The same posts as {@link #listOfPostsContaining} with the thumbnail and the excerpt the post processing kept, for the card
	 * view. The content is not read. The thumbnail is the source as stored, not yet absolute.
	 */
	@Query("""
			select new com.simpleblog.dto.PostSummary(p.id, p.title, p.slug, p.status, p.createdAt, p.publishedAt, p.authorNick,
			  p.thumbnailUrl, p.postSummary)
			from Post p
			where p.type = com.simpleblog.entity.PostType.POST
			  and (p.status = com.simpleblog.entity.PostStatus.PUBLISH or p.authorId = :viewerId)
			  and (:mine = false or p.authorId = :viewerId)
			  and (lower(p.title) like :pattern escape '\\' or lower(p.content) like :pattern escape '\\')
			order by case when :mine = true then p.modifiedAt else coalesce(p.publishedAt, p.createdAt) end desc, p.id desc""")
	List<PostSummary> listOfPostCardsContaining(String pattern, long viewerId, boolean mine, Pageable pageable);

	/**
	 * The posts that carry the tag with this key, with the exposure and the order of {@link #listOfPostsContaining}. The tag comes from
	 * TB_HASHTAG_REF, so a post of type post that carries it is found whatever its status; the status decides who sees it.
	 */
	@Query("""
			select new com.simpleblog.dto.PostSummary(p.id, p.title, p.slug, p.status, p.createdAt, p.publishedAt, p.authorNick)
			from Post p, HashTagRef r, HashTag t
			where t.tagKey = :tagKey and r.tagId = t.id and r.postId = p.id
			  and p.type = com.simpleblog.entity.PostType.POST
			  and (p.status = com.simpleblog.entity.PostStatus.PUBLISH or p.authorId = :viewerId)
			  and (:mine = false or p.authorId = :viewerId)
			order by case when :mine = true then p.modifiedAt else coalesce(p.publishedAt, p.createdAt) end desc, p.id desc""")
	List<PostSummary> listOfPostsTagged(String tagKey, long viewerId, boolean mine, Pageable pageable);

	/** The same posts as {@link #listOfPostsTagged} with the thumbnail and the excerpt the post processing kept, for the card view. */
	@Query("""
			select new com.simpleblog.dto.PostSummary(p.id, p.title, p.slug, p.status, p.createdAt, p.publishedAt, p.authorNick,
			  p.thumbnailUrl, p.postSummary)
			from Post p, HashTagRef r, HashTag t
			where t.tagKey = :tagKey and r.tagId = t.id and r.postId = p.id
			  and p.type = com.simpleblog.entity.PostType.POST
			  and (p.status = com.simpleblog.entity.PostStatus.PUBLISH or p.authorId = :viewerId)
			  and (:mine = false or p.authorId = :viewerId)
			order by case when :mine = true then p.modifiedAt else coalesce(p.publishedAt, p.createdAt) end desc, p.id desc""")
	List<PostSummary> listOfPostCardsTagged(String tagKey, long viewerId, boolean mine, Pageable pageable);

	/**
	 * The published posts with at least one like, most liked first, then the latest published, then the highest id. The pageable only
	 * limits the count. Each one has the thumbnail (as stored, not yet absolute) and the excerpt the post processing kept; the
	 * content is not read.
	 */
	@Query("""
			select new com.simpleblog.dto.PostHighlight(p.id, p.title, p.slug, p.publishedAt, p.authorNick, s.socialCount,
			  p.thumbnailUrl, p.postSummary)
			from Post p join PostSocialStat s on s.postId = p.id
			where p.type = com.simpleblog.entity.PostType.POST
			  and p.status = com.simpleblog.entity.PostStatus.PUBLISH
			  and s.socialCount >= 1
			order by s.socialCount desc, p.publishedAt desc, p.id desc""")
	List<PostHighlight> listOfHighlightRows(Pageable pageable);

	/**
	 * The newest published posts for the feed by publish time, whoever asks: never a draft, a private post or a page. A row
	 * published before the publish time was kept counts its creation time. The pageable only limits the count.
	 */
	@Query("""
			select new com.simpleblog.dto.FeedRow(p.title, p.slug, coalesce(p.publishedAt, p.createdAt), p.modifiedAt) from Post p
			where p.type = com.simpleblog.entity.PostType.POST and p.status = com.simpleblog.entity.PostStatus.PUBLISH
			order by coalesce(p.publishedAt, p.createdAt) desc, p.id desc""")
	List<FeedRow> listOfFeedRows(Pageable pageable);

	/** Every published post for the sitemap, whoever asks: never a draft, a private post or a page. Newest modification first. */
	@Query("""
			select new com.simpleblog.dto.SitemapRow(p.slug, p.modifiedAt) from Post p
			where p.type = com.simpleblog.entity.PostType.POST and p.status = com.simpleblog.entity.PostStatus.PUBLISH
			order by p.modifiedAt desc, p.id desc""")
	List<SitemapRow> listOfSitemapRows();

	Post save(Post post);

	/** Removes the row. Only PostService#deletePost calls it. */
	void delete(Post post);

	/** Whether any row, of any type or status, already has this stored slug. */
	@Query("select count(p) > 0 from Post p where p.slug = :slug")
	boolean slugInUse(String slug);

	/** Whether a row other than this one has this stored slug. */
	@Query("select count(p) > 0 from Post p where p.slug = :slug and p.id <> :id")
	boolean slugInUseExcept(String slug, Long id);

	/**
	 * The content of every post and page, of any status, whose content matches the LIKE pattern, lowercased and escaped
	 * with {@code \}; see LikePattern.
	 */
	@Query("select p.content from Post p where lower(p.content) like :pattern escape '\\'")
	List<String> listOfContentsContaining(String pattern);

	/** The post with this id, locked: a circle link or unlink changes its status under the lock of the circle first. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from Post p where p.id = :id")
	Optional<Post> lockedById(Long id);

	/**
	 * Sets the content of a post without a version change: a comment link added to the body. A bulk update does not bump the
	 * {@code @Version} field, unlike a save.
	 */
	@Modifying
	@Query("update Post p set p.content = :content where p.id = :id")
	int changeContentKeepingVersion(Long id, String content);

	/** Which of these posts the user wrote, in one query: the ids among them whose author is the user. */
	@Query("select p.id from Post p where p.id in :postIds and p.authorId = :authorId")
	List<Long> listOfIdsAuthoredBy(Collection<Long> postIds, long authorId);

	/** The id of the post or page with this slug, read without its entity: a write reads it before its locks, caching no state. */
	@Query("select p.id from Post p where p.slug = :slug")
	Optional<Long> idOfSlug(String slug);

	/** The post or page with this slug, of any status. SLUG is unique across all of them, so there is at most one. */
	@Query("select p from Post p where p.slug = :slug")
	Optional<Post> post(String slug);

	/** Saves and writes at once, so the versioned UPDATE runs now and the row has its new version. */
	Post saveAndFlush(Post post);

	/** The row with this id. */
	Optional<Post> findById(Long id);

	/** The content and the version of the row with this id; empty when it is gone. */
	@Query("select new com.simpleblog.dto.PostContent(p.content, p.version) from Post p where p.id = :id")
	Optional<PostContent> contentOf(Long id);

	/** The hash tags and the version of the post with this id; empty when it is gone or is not of type post, which has no tags. */
	@Query("""
			select new com.simpleblog.dto.PostHashTags(p.id, p.version, p.hashTags) from Post p
			where p.id = :id and p.type = com.simpleblog.entity.PostType.POST""")
	Optional<PostHashTags> hashTagsOf(Long id);

	/** The hash tags of every post of type post, whatever its status, which the rebuild of the tags reads. */
	@Query("""
			select new com.simpleblog.dto.PostHashTags(p.id, p.version, p.hashTags) from Post p
			where p.type = com.simpleblog.entity.PostType.POST order by p.id""")
	List<PostHashTags> listOfHashTags();

	/** The ids of every post, page and template, the rows the migration queues. */
	@Query("select p.id from Post p order by p.id")
	List<Long> listOfAllIds();

	/**
	 * Sets the thumbnail and the summary of the row at this version, and nothing else: the version, the modification time and
	 * the source stay, because processing is not an edit and must not make the next save of the editor a conflict. Answers how
	 * many rows it changed: 0 when a newer save has changed the version or the row is gone.
	 */
	@Transactional
	@Modifying
	@Query("""
			update Post p set p.thumbnailUrl = :thumbnail, p.postSummary = :summary
			where p.id = :id and p.version = :version""")
	int updateProcessed(Long id, Long version, String thumbnail, String summary);

	/** Whether the row still exists, of any type or status: a like request queued for a post deleted since is dropped. */
	boolean existsById(Long id);

}
