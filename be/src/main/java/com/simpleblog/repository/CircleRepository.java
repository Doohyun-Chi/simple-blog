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

	/** The circle with this id, read with a write lock until the transaction ends: the Captains of it are counted under the lock. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Circle c where c.id = :id")
	Optional<Circle> lockedById(long id);

	/** The circles with one of these ids, by name, then id. */
	@Query("select c from Circle c where c.id in :ids order by c.name, c.id")
	List<Circle> listOfCirclesIn(Collection<Long> ids);

}
