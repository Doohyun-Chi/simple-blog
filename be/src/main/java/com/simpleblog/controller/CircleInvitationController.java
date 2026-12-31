package com.simpleblog.controller;

import com.simpleblog.dto.CircleInfo;
import com.simpleblog.dto.CircleInvitationView;
import com.simpleblog.dto.CircleInvitationInput;
import com.simpleblog.dto.CircleInvitationList;
import com.simpleblog.service.CircleInvitationLookup;
import com.simpleblog.service.CircleInvitationService;
import com.simpleblog.service.UserService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The circle invitations, as in be/apispec.yaml. Joining needs a signed-in user; the landing page look does not. */
@RestController
@RequestMapping("/public/api/v1")
public class CircleInvitationController {

	private final CircleInvitationService invitationService;

	private final CircleInvitationLookup lookup;

	private final UserService userService;

	public CircleInvitationController(CircleInvitationService invitationService, CircleInvitationLookup lookup, UserService userService) {
		this.invitationService = invitationService;
		this.lookup = lookup;
		this.userService = userService;
	}

	/** The landing page's look at an invitation; open to anyone, with or without a session, and never cached. */
	@GetMapping("/circle-invitations/{token}")
	public ResponseEntity<CircleInvitationView> showCircleInvitation(@AuthenticationPrincipal OidcUser user, @PathVariable String token) {
		CircleInvitationView view = this.lookup.viewOf(token, this.userService.currentViewerId(), user == null ? null : user.getEmail());
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(view);
	}

	@PostMapping("/circles/{slug}/invitations")
	@ResponseStatus(HttpStatus.CREATED)
	public CircleInvitationList createCircleInvitations(@AuthenticationPrincipal OidcUser user, @PathVariable String slug,
			@RequestBody CircleInvitationInput input) {
		return this.invitationService.invite(slug, this.userService.idOf(user), input);
	}

	@PostMapping("/circle-invitations/{token}/membership")
	@ResponseStatus(HttpStatus.CREATED)
	public CircleInfo acceptCircleInvitation(@AuthenticationPrincipal OidcUser user, @PathVariable String token) {
		return this.invitationService.accept(token, this.userService.idOf(user));
	}

}
