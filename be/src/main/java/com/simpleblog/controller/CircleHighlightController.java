package com.simpleblog.controller;

import com.simpleblog.dto.CircleHighlightList;
import com.simpleblog.service.CircleHighlightService;
import com.simpleblog.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** The most liked posts of a circle, as in be/apispec.yaml. Every endpoint needs a signed-in user. */
@RestController
@RequestMapping("/public/api/v1/circles/{slug}/highlights")
public class CircleHighlightController {

	private final CircleHighlightService highlightService;

	private final UserService userService;

	public CircleHighlightController(CircleHighlightService highlightService, UserService userService) {
		this.highlightService = highlightService;
		this.userService = userService;
	}

	@GetMapping
	public CircleHighlightList listOfCircleHighlights(@AuthenticationPrincipal OidcUser user, @PathVariable String slug,
			@RequestParam(required = false) Integer limit) {
		String origin = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
		return this.highlightService.listOfCircleHighlights(slug, this.userService.idOf(user), limit, origin);
	}

}
