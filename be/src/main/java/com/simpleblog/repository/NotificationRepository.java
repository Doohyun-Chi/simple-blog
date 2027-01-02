package com.simpleblog.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.simpleblog.entity.AuthorKind;
import com.simpleblog.entity.NotificationInbox;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Window;

/** The alerts of the users, see {@link NotificationInbox}. Every query here is JPQL; no foreign key and no check constraint. */
public interface NotificationRepository extends Repository<NotificationInbox, Long> {

	NotificationInbox save(NotificationInbox alert);

	void delete(NotificationInbox alert);


	/** The published alerts of a user that are still unread; the count of the header. */
	@Query("""
			select count(n) from NotificationInbox n
			where n.userId = :userId and n.publishedDatetime is not null and n.readDatetime is null""")
	long countUnread(long userId);

	/** The published alerts of a user, newest first, from the position on. Scrolling needs a derived query, not a string one. */
	Window<NotificationInbox> findWindowByUserIdAndPublishedDatetimeIsNotNullOrderByCreatedDatetimeDescIdDesc(long userId,
			ScrollPosition position, Limit limit);

	/** The published and unread alerts of a user, newest first, from the position on. */
	Window<NotificationInbox> findWindowByUserIdAndPublishedDatetimeIsNotNullAndReadDatetimeIsNullOrderByCreatedDatetimeDescIdDesc(
			long userId, ScrollPosition position, Limit limit);

	/** The published alert of a user with this id; an alert not published yet is not found. */
	@Query("""
			select n from NotificationInbox n
			where n.id = :id and n.userId = :userId and n.publishedDatetime is not null""")
	Optional<NotificationInbox> publishedOf(Long id, long userId);

	/** The alerts with these ids, loaded in the transaction that changes them. */
	@Query("select n from NotificationInbox n where n.id in :ids")
	List<NotificationInbox> listOfIds(Collection<Long> ids);

	/** The waiting alerts, oldest first, to merge. */
	@Query("select n from NotificationInbox n where n.publishedDatetime is null order by n.id")
	List<NotificationInbox> listOfWaiting();

	/** The unread, published body change alert of a user about a post from an actor, newest first: the one a merge updates. */
	@Query("""
			select n from NotificationInbox n
			where n.userId = :userId and n.postId = :postId and n.actorId = :actorId and n.actorKind = :kind and n.title = :title
			  and n.publishedDatetime is not null and n.readDatetime is null
			order by n.createdDatetime desc, n.id desc""")
	List<NotificationInbox> unreadOfBodyChange(long userId, long postId, long actorId, AuthorKind kind, String title);

	/** Updates an alert only while it is unread, in the UPDATE itself: a row read at that moment is not changed. */
	@Modifying
	@Query("""
			update NotificationInbox n set n.createdDatetime = :created, n.message = :message
			where n.id = :id and n.readDatetime is null and n.publishedDatetime is not null""")
	int refreshIfUnread(Long id, LocalDateTime created, String message);

	/** Sets the read time of an unread alert; the first read time stays, and only this column is written. */
	@Modifying(clearAutomatically = true)
	@Query("""
			update NotificationInbox n set n.readDatetime = :now
			where n.id = :id and n.userId = :userId and n.publishedDatetime is not null and n.readDatetime is null""")
	int markReadIfUnread(long id, long userId, LocalDateTime now);

	/** Clears the read time of an alert; only this column is written. */
	@Modifying(clearAutomatically = true)
	@Query("""
			update NotificationInbox n set n.readDatetime = null
			where n.id = :id and n.userId = :userId and n.publishedDatetime is not null""")
	int markUnread(long id, long userId);

	/** Removes the alerts of a post, when it is deleted. */
	@Modifying
	@Query("delete from NotificationInbox n where n.postId = :postId")
	int deleteOfPost(long postId);

	/** Removes the read alerts created before {@code before}; an unread one stays. */
	@Modifying
	@Query("delete from NotificationInbox n where n.readDatetime is not null and n.createdDatetime < :before")
	int deleteReadBefore(LocalDateTime before);

}
