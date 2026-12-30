package com.simpleblog.controller;

import com.simpleblog.dto.CircleMemberCandidateList;
import com.simpleblog.dto.CircleMemberInfo;
import com.simpleblog.dto.CircleMemberInput;
import com.simpleblog.dto.CircleMemberList;
import com.simpleblog.dto.CircleMemberUpdate;
import com.simpleblog.service.CircleMemberService;
import com.simpleblog.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The members of a circle and the member candidates, as in be/apispec.yaml. Every endpoint needs a signed-in member. */
@RestController
@RequestMapping("/public/api/v1/circles/{slug}")
public class CircleMemberController {

	private final CircleMemberService memberService;

	private final UserService userService;

	public CircleMemberController(CircleMemberService memberService, UserService userService) {
		this.memberService = memberService;
		this.userService = userService;
	}

	@GetMapping("/members")
	public CircleMemberList listOfCircleMembers(@AuthenticationPrincipal OidcUser user, @PathVariable String slug) {
		return this.memberService.listOfMembers(slug, this.userService.idOf(user));
	}

	@PostMapping("/members")
	@ResponseStatus(HttpStatus.CREATED)
	public CircleMemberInfo addCircleMember(@AuthenticationPrincipal OidcUser user, @PathVariable String slug,
			@RequestBody CircleMemberInput input) {
		return this.memberService.add(slug, this.userService.idOf(user), input);
	}

	@PutMapping("/members/{userId}")
	public CircleMemberInfo updateCircleMember(@AuthenticationPrincipal OidcUser user, @PathVariable String slug,
			@PathVariable long userId, @RequestBody CircleMemberUpdate input) {
		return this.memberService.change(slug, this.userService.idOf(user), userId, input);
	}

	@DeleteMapping("/members/{userId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void removeCircleMember(@AuthenticationPrincipal OidcUser user, @PathVariable String slug, @PathVariable long userId) {
		this.memberService.remove(slug, this.userService.idOf(user), userId);
	}

	@DeleteMapping("/members/me")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void leaveCircle(@AuthenticationPrincipal OidcUser user, @PathVariable String slug) {
		long userId = this.userService.idOf(user);
		this.memberService.remove(slug, userId, userId);
	}

	@GetMapping("/member-candidates")
	public CircleMemberCandidateList listOfMemberCandidates(@AuthenticationPrincipal OidcUser user, @PathVariable String slug,
			@RequestParam(required = false) String q) {
		return this.memberService.candidates(slug, this.userService.idOf(user), q);
	}

}
