package com.simpleblog.component;

import com.simpleblog.entity.Circle;
import com.simpleblog.entity.CircleMember;
import com.simpleblog.entity.CirclePermission;
import com.simpleblog.exception.CircleForbiddenException;
import com.simpleblog.exception.CircleNotFoundException;
import com.simpleblog.repository.CircleMemberRepository;
import com.simpleblog.repository.CircleRepository;
import org.springframework.stereotype.Component;

/**
 * Decides what a requester may do in a circle. The membership is read on every call and never cached, so a removal takes effect at
 * once, also for a key used from an agent. A circle the requester does not belong to does not exist for them: 404, not 403.
 */
@Component
public class CircleAccess {

	private final CircleRepository circleRepository;

	private final CircleMemberRepository memberRepository;

	public CircleAccess(CircleRepository circleRepository, CircleMemberRepository memberRepository) {
		this.circleRepository = circleRepository;
		this.memberRepository = memberRepository;
	}

	/** The circle with this slug and the requester's membership in it, or 404 when either is missing. For reads. */
	public Membership membershipOf(String slug, long userId) {
		Circle circle = this.circleRepository.findBySlug(slug)
			.orElseThrow(() -> new CircleNotFoundException("No circle has the slug " + slug));
		return memberOf(circle, userId);
	}

	/**
	 * Like {@link #membershipOf}, but the circle row is locked first, so the permissions are read after any change that holds the
	 * lock is committed. A change of the circle's members or permissions must use this, and check the permission only after it.
	 */
	public Membership lockedMembershipOf(String slug, long userId) {
		Circle circle = this.circleRepository.lockedBySlug(slug)
			.orElseThrow(() -> new CircleNotFoundException("No circle has the slug " + slug));
		return memberOf(circle, userId);
	}

	/** Only a Captain of the circle passes; a Crew member is answered 403. */
	public static void requireCaptain(Membership membership) {
		if (!membership.member().isCaptain()) {
			throw new CircleForbiddenException("Only a Captain may do this");
		}
	}

	/** The requester must have the permission, through the group or as an extra one; otherwise 403. */
	public static void requirePermission(Membership membership, CirclePermission permission) {
		if (!membership.member().can(permission)) {
			throw new CircleForbiddenException("The " + permission.code() + " permission is needed");
		}
	}

	private Membership memberOf(Circle circle, long userId) {
		CircleMember member = this.memberRepository.findByCircleIdAndUserId(circle.id(), userId)
			.orElseThrow(() -> new CircleNotFoundException("No circle has the slug " + circle.slug()));
		return new Membership(circle, member);
	}

	/** The circle and the requester's membership of it. */
	public record Membership(Circle circle, CircleMember member) {
	}

}
