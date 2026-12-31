package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

import com.simpleblog.component.CircleAccess.Membership;
import com.simpleblog.component.CircleAccess;
import com.simpleblog.component.LikePattern;
import com.simpleblog.dto.AuditEvent;
import com.simpleblog.dto.CircleMemberCandidate;
import com.simpleblog.dto.CircleMemberCandidateList;
import com.simpleblog.dto.CircleMemberInfo;
import com.simpleblog.dto.CircleMemberInput;
import com.simpleblog.dto.CircleMemberList;
import com.simpleblog.dto.CircleMemberUpdate;
import com.simpleblog.dto.CircleWelcomeMail;
import com.simpleblog.entity.AuditAction;
import com.simpleblog.entity.BlogUser;
import com.simpleblog.entity.Circle;
import com.simpleblog.entity.CircleMember;
import com.simpleblog.entity.CirclePermission;
import com.simpleblog.entity.CirclePermissionGroup;
import com.simpleblog.entity.CircleRole;
import com.simpleblog.entity.UserSetting;
import com.simpleblog.exception.CircleConflictException;
import com.simpleblog.exception.CircleNotFoundException;
import com.simpleblog.exception.InvalidCircleException;
import com.simpleblog.repository.CircleMemberRepository;
import com.simpleblog.repository.PostAclRepository;
import com.simpleblog.repository.UserRepository;
import com.simpleblog.repository.UserSettingRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The members of a circle: listing, adding an existing user as Crew, changing a member and removing or leaving. The Captain count
 * is read under the lock of the circle row, so two Captains leaving at once cannot leave the circle without one.
 */
@Service
public class CircleMemberService {

	static final int CANDIDATE_MAX = 20;

	private static final int QUERY_MIN = 2;

	private static final int QUERY_MAX = 60;

	private final CircleMemberRepository memberRepository;

	private final CircleAccess access;

	private final UserRepository userRepository;

	private final UserSettingRepository settingRepository;

	private final PostAclRepository postAclRepository;

	private final LikePattern likePattern;

	private final Clock clock;

	private final ApplicationEventPublisher events;

	public CircleMemberService(CircleMemberRepository memberRepository, CircleAccess access,
			UserRepository userRepository, UserSettingRepository settingRepository, PostAclRepository postAclRepository,
			LikePattern likePattern, Clock clock, ApplicationEventPublisher events) {
		this.memberRepository = memberRepository;
		this.access = access;
		this.userRepository = userRepository;
		this.settingRepository = settingRepository;
		this.postAclRepository = postAclRepository;
		this.likePattern = likePattern;
		this.clock = clock;
		this.events = events;
	}

	/** The members, Captains first; the email is shown only to a Captain. */
	@Transactional(readOnly = true)
	public CircleMemberList listOfMembers(String slug, long userId) {
		Membership membership = this.access.membershipOf(slug, userId);
		boolean captain = membership.member().isCaptain();
		return new CircleMemberList(this.memberRepository.listOfMembers(membership.circle().id()).stream()
			.map((row) -> CircleMemberInfo.of(row.member(), row.nick(), captain ? row.email() : null))
			.toList());
	}

	/** Adds an existing user as Crew, with the group (default EDITOR) and the extra permissions (default none). Needs ADD. */
	@Transactional
	public CircleMemberInfo add(String slug, long userId, CircleMemberInput input) {
		Membership membership = this.access.lockedMembershipOf(slug, userId);
		CircleAccess.requirePermission(membership, CirclePermission.ADD);
		long newUserId = requireUserId(input.userId());
		CirclePermissionGroup group = input.permissionGroup() == null ? CirclePermissionGroup.EDITOR : input.permissionGroup();
		refuseShare(input.permissions());
		Set<CirclePermission> extra = CirclePermission.enumSetOf(listOrEmpty(input.permissions()));
		BlogUser user = this.userRepository.findById(newUserId)
			.orElseThrow(() -> new CircleNotFoundException("No user has the id " + newUserId));
		long circleId = membership.circle().id();
		if (this.memberRepository.existsByCircleIdAndUserId(circleId, newUserId)) {
			throw new CircleConflictException("The user is a member of the circle already");
		}
		CircleMember member = this.memberRepository.save(
				CircleMember.of(circleId, newUserId, CircleRole.CREW, group, extra, siteNow()));
		this.events.publishEvent(AuditEvent.ofCircle(userId, circleId, AuditAction.MEMBER_JOIN, newUserId));
		this.events.publishEvent(welcomeOf(membership.circle(), newUserId, user.email(), userId));
		return infoOf(member, membership.member().isCaptain() ? user.email() : null);
	}

	/**
	 * Changes the role, the group and the extra permissions of a member; a Captain only. The last Captain cannot become Crew. The
	 * answer holds the values as stored.
	 */
	@Transactional
	public CircleMemberInfo change(String slug, long userId, long targetUserId, CircleMemberUpdate input) {
		Membership membership = this.access.lockedMembershipOf(slug, userId);
		CircleAccess.requireCaptain(membership);
		validUpdate(input);
		long circleId = membership.circle().id();
		CircleMember target = memberOf(circleId, targetUserId);
		if (target.isCaptain() && input.role() == CircleRole.CREW && lastCaptain(circleId)) {
			throw new CircleConflictException("The last Captain cannot become Crew; designate another Captain first");
		}
		CircleRole role = target.role();
		CirclePermissionGroup group = target.permissionGroup();
		Set<CirclePermission> extra = Set.copyOf(target.permissions());
		target.change(input.role(), input.permissionGroup(), CirclePermission.enumSetOf(listOrEmpty(input.permissions())));
		publishChanges(userId, circleId, target, role, group, extra);
		return infoOf(target, emailOf(targetUserId));
	}

	/**
	 * Removes a member, or leaves when the member is the requester; another member needs REMOVE. The member's grants on the posts
	 * of the circle are deleted; the posts and their history stay. The last Captain cannot leave or be removed.
	 */
	@Transactional
	public void remove(String slug, long userId, long targetUserId) {
		Membership membership = this.access.lockedMembershipOf(slug, userId);
		if (userId != targetUserId) {
			CircleAccess.requirePermission(membership, CirclePermission.REMOVE);
		}
		long circleId = membership.circle().id();
		CircleMember target = memberOf(circleId, targetUserId);
		if (target.isCaptain() && lastCaptain(circleId)) {
			throw new CircleConflictException("The last Captain cannot leave or be removed; designate another Captain first");
		}
		this.memberRepository.delete(target);
		this.postAclRepository.deleteOfMember(circleId, targetUserId);
		this.events.publishEvent(AuditEvent.ofCircle(userId, circleId, AuditAction.MEMBER_REMOVE, targetUserId));
	}

	private void publishChanges(long userId, long circleId, CircleMember target, CircleRole role, CirclePermissionGroup group,
			Set<CirclePermission> extra) {
		if (target.role() != role) {
			this.events.publishEvent(AuditEvent.ofCircle(userId, circleId, AuditAction.ROLE_CHANGE, target.userId()));
		}
		if (target.permissionGroup() != group || !target.permissions().equals(extra)) {
			this.events.publishEvent(AuditEvent.ofCircle(userId, circleId, AuditAction.PERMISSION_CHANGE, target.userId()));
		}
	}

	/** The users whose nick name contains {@code q}, who are not members yet; for a requester with ADD. At most 20 of them. */
	@Transactional(readOnly = true)
	public CircleMemberCandidateList candidates(String slug, long userId, String q) {
		Membership membership = this.access.membershipOf(slug, userId);
		CircleAccess.requirePermission(membership, CirclePermission.ADD);
		String query = validQuery(q);
		List<UserSetting> found = this.memberRepository.listOfCandidates(membership.circle().id(), this.likePattern.containing(query),
				PageRequest.of(0, CANDIDATE_MAX));
		return new CircleMemberCandidateList(found.stream().map(CircleMemberCandidate::from).toList());
	}

	/** The welcome mail of the new member, which is sent once the adding is committed: the circle and who added the member. */
	private CircleWelcomeMail welcomeOf(Circle circle, long newUserId, String email, long adderId) {
		String adderNick = this.settingRepository.findById(adderId).map(UserSetting::nick).orElse(null);
		return new CircleWelcomeMail(newUserId, email, circle.slug(), circle.name(), circle.description(), adderNick);
	}

	private CircleMember memberOf(long circleId, long userId) {
		return this.memberRepository.findByCircleIdAndUserId(circleId, userId)
			.orElseThrow(() -> new CircleNotFoundException("The user is not a member of the circle"));
	}

	/** True when the circle has at most one Captain, which is the one about to change. Called under the circle lock. */
	private boolean lastCaptain(long circleId) {
		return this.memberRepository.countByCircleIdAndRole(circleId, CircleRole.CAPTAIN) <= 1;
	}

	private void validUpdate(CircleMemberUpdate input) {
		refuseShare(input.permissions());
		if (input.role() == null || input.permissionGroup() == null || input.permissions() == null) {
			throw new InvalidCircleException("role, permissionGroup and permissions are required");
		}
		if (input.role() == CircleRole.CAPTAIN && input.permissionGroup() != CirclePermissionGroup.ALL) {
			throw new InvalidCircleException("A Captain has the permission group ALL");
		}
	}

	/** SHARE is not granted in this stage: no endpoint grants or checks it, so a request that names it is refused. */
	private static void refuseShare(List<CirclePermission> permissions) {
		if (permissions != null && permissions.contains(CirclePermission.SHARE)) {
			throw new InvalidCircleException("SHARE cannot be granted in this stage");
		}
	}

	private static long requireUserId(Long userId) {
		if (userId == null) {
			throw new InvalidCircleException("userId is required");
		}
		return userId;
	}

	private static <T> List<T> listOrEmpty(List<T> items) {
		return items == null ? List.of() : items;
	}

	/** The query as given, when it has 2 to 60 characters. */
	private static String validQuery(String query) {
		int length = query == null ? 0 : query.codePointCount(0, query.length());
		if (length < QUERY_MIN || length > QUERY_MAX) {
			throw new InvalidCircleException("q must be from " + QUERY_MIN + " to " + QUERY_MAX + " characters");
		}
		return query;
	}

	/** The member as a Captain's answer shows it: its nick name and, when given, its email. */
	private CircleMemberInfo infoOf(CircleMember member, String email) {
		String nick = this.settingRepository.findById(member.userId()).map(UserSetting::nick).orElse(null);
		return CircleMemberInfo.of(member, nick, email);
	}

	private String emailOf(long userId) {
		return this.userRepository.findById(userId).map(BlogUser::email).orElse(null);
	}

	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
