package com.simpleblog.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import com.simpleblog.component.CircleInvitationTokens;
import com.simpleblog.dto.CircleInvitationState;
import com.simpleblog.dto.CircleInvitationView;
import com.simpleblog.entity.Circle;
import com.simpleblog.entity.CircleInvitation;
import com.simpleblog.entity.UserSetting;
import com.simpleblog.exception.CircleGoneException;
import com.simpleblog.exception.CircleNotFoundException;
import com.simpleblog.repository.CircleInvitationRepository;
import com.simpleblog.repository.CircleMemberRepository;
import com.simpleblog.repository.CircleRepository;
import com.simpleblog.repository.UserSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Answers what an invitation is for, without using its token. A member of the circle is answered first, even when the token is used
 * or expired; then an unknown token is 404, a used or expired one 410; then the account decides between open and wrongAccount.
 */
@Service
public class CircleInvitationLookup {

	private static final String UNKNOWN_NICK = "회원";

	private final CircleInvitationRepository invitationRepository;

	private final CircleRepository circleRepository;

	private final CircleMemberRepository memberRepository;

	private final UserSettingRepository settingRepository;

	private final Clock clock;

	public CircleInvitationLookup(CircleInvitationRepository invitationRepository, CircleRepository circleRepository,
			CircleMemberRepository memberRepository, UserSettingRepository settingRepository, Clock clock) {
		this.invitationRepository = invitationRepository;
		this.circleRepository = circleRepository;
		this.memberRepository = memberRepository;
		this.settingRepository = settingRepository;
		this.clock = clock;
	}

	/**
	 * The invitation of the token as the requester sees it. {@code viewerId} is the signed-in user's id, or the anonymous id;
	 * {@code accountEmail} is the signed-in account's address, null for a visitor without a session.
	 */
	@Transactional(readOnly = true)
	public CircleInvitationView viewOf(String token, long viewerId, String accountEmail) {
		CircleInvitation invitation = this.invitationRepository.findByTokenHash(CircleInvitationTokens.hashOf(token))
			.orElseThrow(() -> new CircleNotFoundException("No invitation has this token"));
		Circle circle = this.circleRepository.findById(invitation.circleId())
			.orElseThrow(() -> new CircleNotFoundException("No circle has this invitation"));
		if (this.memberRepository.existsByCircleIdAndUserId(circle.id(), viewerId)) {
			return viewOf(invitation, circle, CircleInvitationState.MEMBER, circle.slug());
		}
		if (!invitation.isUsableAt(siteNow())) {
			throw new CircleGoneException("The invitation has expired or was already used");
		}
		CircleInvitationState state = accountEmail != null
				&& !CircleInvitationService.normalize(accountEmail).equals(invitation.email())
				? CircleInvitationState.WRONG_ACCOUNT
				: CircleInvitationState.OPEN;
		return viewOf(invitation, circle, state, null);
	}

	private CircleInvitationView viewOf(CircleInvitation invitation, Circle circle, CircleInvitationState state, String slug) {
		return new CircleInvitationView(circle.name(), circle.description(), nickOf(invitation.inviterUserId()),
				invitation.expiresDatetime(), state, slug);
	}

	private String nickOf(long userId) {
		return this.settingRepository.findById(userId).map(UserSetting::nick).orElse(UNKNOWN_NICK);
	}

	private LocalDateTime siteNow() {
		return LocalDateTime.now(this.clock).truncatedTo(ChronoUnit.SECONDS);
	}

}
