package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import com.simpleblog.component.CircleAccess.Membership;
import com.simpleblog.component.CircleAccess;
import com.simpleblog.component.CircleInvitationTokens;
import com.simpleblog.dto.AuditEvent;
import com.simpleblog.dto.ChangeActor;
import com.simpleblog.dto.ChangeEvent;
import com.simpleblog.dto.CircleInvitationInfo;
import com.simpleblog.dto.CircleInvitationMail;
import com.simpleblog.entity.AuditAction;
import com.simpleblog.entity.Circle;
import com.simpleblog.entity.CircleInvitation;
import com.simpleblog.entity.CirclePermission;
import com.simpleblog.entity.UserSetting;
import com.simpleblog.repository.CircleInvitationRepository;
import com.simpleblog.repository.UserSettingRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Saves the pending invitation of one address and commits it, before the mail is sent: the circle is not locked while the mail goes
 * out. A failed mail leaves the invitation pending; a retry of the request replaces it with a new token.
 */
@Service
public class CircleInvitationWriter {

	private static final String UNKNOWN_NICK = "회원";

	private final CircleAccess access;

	private final CircleInvitationRepository invitationRepository;

	private final CircleInvitationTokens tokens;

	private final UserSettingRepository settingRepository;

	private final Clock clock;

	private final ApplicationEventPublisher events;

	public CircleInvitationWriter(CircleAccess access, CircleInvitationRepository invitationRepository, CircleInvitationTokens tokens,
			UserSettingRepository settingRepository, Clock clock, ApplicationEventPublisher events) {
		this.access = access;
		this.invitationRepository = invitationRepository;
		this.tokens = tokens;
		this.settingRepository = settingRepository;
		this.clock = clock;
		this.events = events;
	}

	/** An invitation saved and committed, with the mail that is to be sent for it. */
	public record PendingInvitation(CircleInvitationInfo info, CircleInvitationMail mail) {
	}

	/** Replaces the pending invitation of the normalized address with a new one, committed. Needs INVITE. */
	@Transactional
	public PendingInvitation save(String slug, long inviterId, String email) {
		Membership membership = this.access.lockedMembershipOf(slug, inviterId);
		CircleAccess.requirePermission(membership, CirclePermission.INVITE);
		Circle circle = membership.circle();
		LocalDateTime now = siteNow();
		String token = this.tokens.newToken();
		this.invitationRepository.deletePendingOf(circle.id(), email);
		CircleInvitation saved = this.invitationRepository.save(
				CircleInvitation.of(circle.id(), email, CircleInvitationTokens.hashOf(token), inviterId, now));
		this.events.publishEvent(AuditEvent.ofCircle(inviterId, circle.id(), AuditAction.MEMBER_INVITE, null));
		this.events.publishEvent(new ChangeEvent.CircleInvited(circle.id(), email, ChangeActor.current(inviterId)));
		return new PendingInvitation(new CircleInvitationInfo(email, saved.expiresDatetime()),
				new CircleInvitationMail(email, circle.name(), circle.description(), nickOf(inviterId), token,
					saved.expiresDatetime()));
	}

	private String nickOf(long userId) {
		return this.settingRepository.findById(userId).map(UserSetting::nick).orElse(UNKNOWN_NICK);
	}

	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
