package com.simpleblog.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.simpleblog.entity.Circle;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import jakarta.persistence.LockModeType;

/** The circles. A circle is never deleted through the API, and its slug never changes after creation. */
public interface CircleRepository extends Repository<Circle, Long> {

	Circle save(Circle circle);

	Optional<Circle> findById(Long id);

	Optional<Circle> findBySlug(String slug);

	boolean existsBySlug(String slug);

	/**
	 * The circle with this slug, read with a write lock until the transaction ends. It is the first read of a change, so the snapshot
	 * the transaction reads from is taken after the lock: the membership and the Captains read next are the committed ones.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Circle c where c.slug = :slug")
	Optional<Circle> lockedBySlug(String slug);

	/** The circle with this id, locked: the invitation accept locks it before the invitation row, as the invite writer does. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Circle c where c.id = :id")
	Optional<Circle> lockedById(Long id);

	/** The circles with one of these ids, by name, then id. */
	@Query("select c from Circle c where c.id in :ids order by c.name, c.id")
	List<Circle> listOfCirclesIn(Collection<Long> ids);

}
