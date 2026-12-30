package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import com.simpleblog.component.CircleAccess;
import com.simpleblog.component.CircleAccess.Membership;
import com.simpleblog.component.CircleInvitationMailer;
import com.simpleblog.component.CircleInvitationTokens;
import com.simpleblog.dto.CircleInvitationInfo;
import com.simpleblog.dto.CircleInvitationMail;
import com.simpleblog.entity.Circle;
import com.simpleblog.entity.CircleInvitation;
import com.simpleblog.entity.CirclePermission;
import com.simpleblog.entity.UserSetting;
import com.simpleblog.repository.CircleInvitationRepository;
import com.simpleblog.repository.UserSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Invites one address, in a transaction of its own: the pending invitation of the address is replaced, then the mail is sent. When
 * the mail fails the transaction is rolled back, so the previous pending invitation of the address stays.
 */
@Service
public class CircleInvitationWriter {

	private static final String UNKNOWN_NICK = "회원";

	private final CircleAccess access;

	private final CircleInvitationRepository invitationRepository;

	private final CircleInvitationTokens tokens;

	private final CircleInvitationMailer mailer;

	private final UserSettingRepository settingRepository;

	private final Clock clock;

	public CircleInvitationWriter(CircleAccess access, CircleInvitationRepository invitationRepository, CircleInvitationTokens tokens,
			CircleInvitationMailer mailer, UserSettingRepository settingRepository, Clock clock) {
		this.access = access;
		this.invitationRepository = invitationRepository;
		this.tokens = tokens;
		this.mailer = mailer;
		this.settingRepository = settingRepository;
		this.clock = clock;
	}

	/** Invites the normalized address to the circle; needs INVITE. Returns the invitation as sent. */
	@Transactional
	public CircleInvitationInfo invite(String slug, long inviterId, String email) {
		Membership membership = this.access.lockedMembershipOf(slug, inviterId);
		CircleAccess.requirePermission(membership, CirclePermission.INVITE);
		Circle circle = membership.circle();
		LocalDateTime now = siteNow();
		String token = this.tokens.newToken();
		this.invitationRepository.deletePendingOf(circle.id(), email);
		CircleInvitation saved = this.invitationRepository.save(
				CircleInvitation.of(circle.id(), email, CircleInvitationTokens.hashOf(token), inviterId, now));
		this.mailer.send(new CircleInvitationMail(email, circle.name(), circle.description(), nickOf(inviterId), token));
		return new CircleInvitationInfo(email, saved.expiresDatetime());
	}

	private String nickOf(long userId) {
		return this.settingRepository.findById(userId).map(UserSetting::nick).orElse(UNKNOWN_NICK);
	}

	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
