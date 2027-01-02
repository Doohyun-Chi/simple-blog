package com.simpleblog.repository;

import java.util.List;
import java.util.Optional;

import com.simpleblog.dto.CircleMemberRow;
import com.simpleblog.entity.CircleMember;
import com.simpleblog.entity.CircleRole;
import com.simpleblog.entity.UserSetting;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/**
 * The memberships of the circles. Every lookup names the circle or the user, and the authority of a request is read here each time
 * and never cached.
 */
public interface CircleMemberRepository extends Repository<CircleMember, Long> {

	CircleMember save(CircleMember member);

	void delete(CircleMember member);

	Optional<CircleMember> findByCircleIdAndUserId(Long circleId, Long userId);

	boolean existsByCircleIdAndUserId(Long circleId, Long userId);

	List<CircleMember> findAllByCircleId(Long circleId);

	List<CircleMember> findAllByUserId(Long userId);

	long countByCircleIdAndRole(Long circleId, CircleRole role);

	/** The members of the circle with their sign-in email and nick name: Captains first, then by join date, oldest first. */
	@Query("""
			select new com.simpleblog.dto.CircleMemberRow(m, u.email, s.nick)
			from CircleMember m
			join BlogUser u on u.id = m.userId
			left join UserSetting s on s.userId = m.userId
			where m.circleId = :circleId
			order by case when m.role = com.simpleblog.entity.CircleRole.CAPTAIN then 0 else 1 end, m.joinedDate, m.id""")
	List<CircleMemberRow> listOfMembers(long circleId);

	/**
	 * The users whose nick name matches the LIKE pattern and who are not members of the circle, by nick name, then id. A user
	 * without a nick name never matches.
	 */
	@Query("""
			select s from UserSetting s
			where lower(s.nick) like :pattern escape '\\'
			  and s.userId not in (select m.userId from CircleMember m where m.circleId = :circleId)
			order by s.nick, s.userId""")
	List<UserSetting> listOfCandidates(long circleId, String pattern, Pageable pageable);

}
