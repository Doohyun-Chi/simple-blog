package com.simpleblog.repository;

import java.util.Optional;

import com.simpleblog.entity.CircleInvitation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface CircleInvitationRepository extends JpaRepository<CircleInvitation, Long> {

	/** The invitation with this token hash, locked so that two accepts of one token cannot both succeed. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select i from CircleInvitation i where i.tokenHash = :tokenHash")
	Optional<CircleInvitation> lockedByTokenHash(String tokenHash);

	/** The invitation with this token hash, read without a lock, for the landing page that only looks at it. */
	Optional<CircleInvitation> findByTokenHash(String tokenHash);

	/** The circle of the invitation with this token hash, read without a lock: the circle is locked before the invitation row. */
	@Query("select i.circleId from CircleInvitation i where i.tokenHash = :tokenHash")
	Optional<Long> circleIdOf(String tokenHash);

	/** Removes the pending invitations of one address in one circle, so that a new one replaces them. Used ones stay. */
	@Modifying
	@Query("delete from CircleInvitation i where i.circleId = :circleId and i.email = :email and i.usedDatetime is null")
	void deletePendingOf(Long circleId, String email);

}
