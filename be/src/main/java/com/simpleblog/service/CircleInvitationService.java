package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import com.simpleblog.component.CircleInvitationMailer;
import com.simpleblog.component.CircleInvitationTokens;
import com.simpleblog.dto.AuditEvent;
import com.simpleblog.dto.ChangeActor;
import com.simpleblog.dto.ChangeEvent;
import com.simpleblog.dto.CircleInfo;
import com.simpleblog.dto.CircleInvitationInfo;
import com.simpleblog.dto.CircleInvitationInput;
import com.simpleblog.dto.CircleInvitationList;
import com.simpleblog.entity.AuditAction;
import com.simpleblog.entity.BlogUser;
import com.simpleblog.entity.Circle;
import com.simpleblog.entity.CircleInvitation;
import com.simpleblog.entity.CircleMember;
import com.simpleblog.entity.CirclePermission;
import com.simpleblog.entity.CirclePermissionGroup;
import com.simpleblog.entity.CircleRole;
import com.simpleblog.exception.CircleConflictException;
import com.simpleblog.exception.CircleForbiddenException;
import com.simpleblog.exception.CircleGoneException;
import com.simpleblog.exception.CircleNotFoundException;
import com.simpleblog.exception.InvalidCircleException;
import com.simpleblog.repository.CircleInvitationRepository;
import com.simpleblog.repository.CircleMemberRepository;
import com.simpleblog.repository.CircleRepository;
import com.simpleblog.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sends circle invitations and accepts them. A request invites its addresses one by one; the first failed mail stops it, and the
 * addresses before it keep their new invitations.
 */
@Service
public class CircleInvitationService {

	private static final int MAX_EMAILS = 20;

	private static final int MAX_EMAIL_LENGTH = 320;

	private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

	private final CircleInvitationWriter writer;

	private final CircleInvitationRepository invitationRepository;

	private final CircleRepository circleRepository;

	private final CircleMemberRepository memberRepository;

	private final UserRepository userRepository;

	private final CircleInvitationMailer mailer;

	private final CircleInvitationTokens tokens;

	private final Clock clock;

	private final ApplicationEventPublisher events;

	public CircleInvitationService(CircleInvitationWriter writer, CircleInvitationRepository invitationRepository,
			CircleRepository circleRepository, CircleMemberRepository memberRepository, UserRepository userRepository,
			CircleInvitationMailer mailer, CircleInvitationTokens tokens, Clock clock, ApplicationEventPublisher events) {
		this.writer = writer;
		this.mailer = mailer;
		this.invitationRepository = invitationRepository;
		this.circleRepository = circleRepository;
		this.memberRepository = memberRepository;
		this.userRepository = userRepository;
		this.tokens = tokens;
		this.clock = clock;
		this.events = events;
	}

	/** Invites each address of the request; the addresses are checked first, so a bad one changes nothing. */
	public CircleInvitationList invite(String slug, long userId, CircleInvitationInput input) {
		List<String> emails = emailsOf(input);
		List<CircleInvitationInfo> sent = new ArrayList<>();
		for (String email : emails) {
			CircleInvitationWriter.PendingInvitation pending = this.writer.save(slug, userId, email);
			this.mailer.send(pending.mail());
			sent.add(pending.info());
		}
		return new CircleInvitationList(sent);
	}

	/** Makes the requester a CREW member with EDITOR, then marks the invitation used. Checked in the order the spec states. */
	@Transactional
	public CircleInfo accept(String token, long userId) {
		String tokenHash = CircleInvitationTokens.hashOf(token);
		Circle circle = lockedCircleOf(tokenHash);
		CircleInvitation invitation = this.invitationRepository.lockedByTokenHash(tokenHash)
			.orElseThrow(() -> new CircleNotFoundException("No invitation has this token"));
		LocalDateTime now = siteNow();
		if (!invitation.isUsableAt(now)) {
			throw new CircleGoneException("The invitation has expired or was already used");
		}
		requireInvitedEmail(invitation, userId);
		if (this.memberRepository.existsByCircleIdAndUserId(circle.id(), userId)) {
			throw new CircleConflictException("The user is a member of the circle already");
		}
		CircleMember member = this.memberRepository.save(
				CircleMember.of(circle.id(), userId, CircleRole.CREW, CirclePermissionGroup.EDITOR, EnumSet.noneOf(CirclePermission.class), now));
		invitation.markUsed(now);
		this.events.publishEvent(AuditEvent.ofCircle(userId, circle.id(), AuditAction.MEMBER_JOIN, userId));
		this.events.publishEvent(new ChangeEvent.CircleMemberJoined(circle.id(), userId, false, ChangeActor.current(userId)));
		return CircleInfo.of(circle, member);
	}

	/** The circle of the token, locked before the invitation row: the order the invite writer uses too, so the two cannot deadlock. */
	private Circle lockedCircleOf(String tokenHash) {
		Long circleId = this.invitationRepository.circleIdOf(tokenHash)
			.orElseThrow(() -> new CircleNotFoundException("No invitation has this token"));
		return this.circleRepository.lockedById(circleId)
			.orElseThrow(() -> new CircleNotFoundException("No circle has this invitation"));
	}

	private void requireInvitedEmail(CircleInvitation invitation, long userId) {
		String accountEmail = this.userRepository.findById(userId).map(BlogUser::email).orElse("");
		if (!normalize(accountEmail).equals(invitation.email())) {
			throw new CircleForbiddenException("The invitation was sent to another address");
		}
	}

	/** The normalized addresses of the request, without duplicates; the count is checked before duplicates are removed. */
	private static List<String> emailsOf(CircleInvitationInput input) {
		if (input.emails() == null || input.emails().isEmpty() || input.emails().size() > MAX_EMAILS) {
			throw new InvalidCircleException("emails must hold 1 to " + MAX_EMAILS + " addresses");
		}
		return input.emails().stream()
			.map(CircleInvitationService::validEmail)
			.distinct()
			.toList();
	}

	private static String validEmail(String raw) {
		String email = normalize(raw);
		if (email.length() > MAX_EMAIL_LENGTH || !EMAIL.matcher(email).matches()) {
			throw new InvalidCircleException("An address is not an email address");
		}
		return email;
	}

	/** The address as stored and compared: trimmed and lower cased. A missing address becomes the empty string. */
	static String normalize(String raw) {
		return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
	}

	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
