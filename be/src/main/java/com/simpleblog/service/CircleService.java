package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.simpleblog.component.CircleAccess.Membership;
import com.simpleblog.component.CircleAccess;
import com.simpleblog.component.PostFieldRules;
import com.simpleblog.dto.AuditEvent;
import com.simpleblog.dto.CircleInfo;
import com.simpleblog.dto.CircleInput;
import com.simpleblog.dto.CircleList;
import com.simpleblog.dto.CircleUpdate;
import com.simpleblog.entity.AuditAction;
import com.simpleblog.entity.Circle;
import com.simpleblog.entity.CircleMember;
import com.simpleblog.entity.CirclePermissionGroup;
import com.simpleblog.entity.CircleRole;
import com.simpleblog.exception.CircleConflictException;
import com.simpleblog.exception.InvalidCircleException;
import com.simpleblog.repository.CircleMemberRepository;
import com.simpleblog.repository.CircleRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The circles: listing the ones a user belongs to, creating one, showing it and changing its name, description and default. */
@Service
public class CircleService {

	static final int NAME_MAX = 128;

	static final int DESC_MAX = 1024;

	private final CircleRepository circleRepository;

	private final CircleMemberRepository memberRepository;

	private final CircleAccess access;

	private final PostFieldRules fieldRules;

	private final Clock clock;

	private final ApplicationEventPublisher events;

	public CircleService(CircleRepository circleRepository, CircleMemberRepository memberRepository, CircleAccess access,
			PostFieldRules fieldRules, Clock clock, ApplicationEventPublisher events) {
		this.circleRepository = circleRepository;
		this.memberRepository = memberRepository;
		this.access = access;
		this.fieldRules = fieldRules;
		this.clock = clock;
		this.events = events;
	}

	/** The circles the user is a member of, by name, then id, each with the user's own membership. */
	@Transactional(readOnly = true)
	public CircleList listOfCircles(long userId) {
		Map<Long, CircleMember> byCircle = this.memberRepository.findAllByUserId(userId).stream()
			.collect(Collectors.toMap(CircleMember::circleId, Function.identity()));
		if (byCircle.isEmpty()) {
			return new CircleList(List.of());
		}
		return new CircleList(this.circleRepository.listOfCirclesIn(byCircle.keySet()).stream()
			.map((circle) -> CircleInfo.of(circle, byCircle.get(circle.id())))
			.toList());
	}

	/** Creates a circle; its creator becomes the first Captain, with the ALL group. The slug must be unused. */
	@Transactional
	public CircleInfo create(long userId, CircleInput input) {
		String slug = this.fieldRules.requireValidSlug(input.slug());
		String name = validName(input.name());
		String desc = validDesc(input.desc());
		if (this.circleRepository.existsBySlug(slug)) {
			throw new CircleConflictException("Another circle has the slug " + slug);
		}
		LocalDateTime now = siteNow();
		Circle circle = saved(Circle.of(slug, name, desc, Boolean.TRUE.equals(input.allowCoedit()), now));
		CircleMember captain = this.memberRepository.save(
				CircleMember.of(circle.id(), userId, CircleRole.CAPTAIN, CirclePermissionGroup.ALL, Set.of(), now));
		this.events.publishEvent(AuditEvent.ofCircle(userId, circle.id(), AuditAction.CIRCLE_CREATE, null));
		return CircleInfo.of(circle, captain);
	}

	/** The circle with this slug, for a member; a user who is not one gets 404. */
	@Transactional(readOnly = true)
	public CircleInfo show(String slug, long userId) {
		Membership membership = this.access.membershipOf(slug, userId);
		return CircleInfo.of(membership.circle(), membership.member());
	}

	/** Changes the name, the description and the co-editing default; a Captain only. The slug does not change. */
	@Transactional
	public CircleInfo update(String slug, long userId, CircleUpdate input) {
		Membership membership = this.access.lockedMembershipOf(slug, userId);
		CircleAccess.requireCaptain(membership);
		String name = validName(input.name());
		String desc = validDesc(input.desc());
		if (input.allowCoedit() == null) {
			throw new InvalidCircleException("allowCoedit is required");
		}
		Circle circle = membership.circle();
		boolean renamed = !name.equals(circle.name()) || !Objects.equals(desc, circle.description());
		boolean coedit = circle.allowCoedit() != input.allowCoedit();
		circle.change(name, desc, input.allowCoedit());
		if (renamed) {
			this.events.publishEvent(AuditEvent.ofCircle(userId, circle.id(), AuditAction.CIRCLE_UPDATE, null));
		}
		if (coedit) {
			this.events.publishEvent(AuditEvent.ofCircle(userId, circle.id(), AuditAction.CIRCLE_COEDIT_DEFAULT, null));
		}
		return CircleInfo.of(membership.circle(), membership.member());
	}

	/** The name, trimmed, from 1 to 128 characters. */
	static String validName(String name) {
		String text = name == null ? "" : name.trim();
		if (text.isEmpty() || text.codePointCount(0, text.length()) > NAME_MAX) {
			throw new InvalidCircleException("name must be from 1 to " + NAME_MAX + " characters");
		}
		return text;
	}

	/** The description as given, or null when it is blank; at most 1024 characters. */
	static String validDesc(String desc) {
		if (desc == null || desc.isBlank()) {
			return null;
		}
		if (desc.codePointCount(0, desc.length()) > DESC_MAX) {
			throw new InvalidCircleException("desc must be at most " + DESC_MAX + " characters");
		}
		return desc;
	}

	/** Saves the new circle. A slug that another request saved in the meantime fails the unique index, and is answered as 409. */
	private Circle saved(Circle circle) {
		try {
			return this.circleRepository.save(circle);
		}
		catch (DataIntegrityViolationException ex) {
			throw new CircleConflictException("Another circle has the slug " + circle.slug());
		}
	}

	/** Now in KST, in whole seconds like the other dates of the API. */
	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
