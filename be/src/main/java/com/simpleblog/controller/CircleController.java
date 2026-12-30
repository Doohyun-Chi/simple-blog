package com.simpleblog.controller;

import com.simpleblog.dto.CircleInfo;
import com.simpleblog.dto.CircleInput;
import com.simpleblog.dto.CircleList;
import com.simpleblog.dto.CircleUpdate;
import com.simpleblog.service.CircleService;
import com.simpleblog.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The circles, as in be/apispec.yaml. Every endpoint needs a signed-in user; the membership is checked by CircleService. */
@RestController
@RequestMapping("/public/api/v1/circles")
public class CircleController {

	private final CircleService circleService;

	private final UserService userService;

	public CircleController(CircleService circleService, UserService userService) {
		this.circleService = circleService;
		this.userService = userService;
	}

	@GetMapping
	public CircleList listOfCircles(@AuthenticationPrincipal OidcUser user) {
		return this.circleService.listOfCircles(this.userService.idOf(user));
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public CircleInfo createCircle(@AuthenticationPrincipal OidcUser user, @RequestBody CircleInput input) {
		return this.circleService.create(this.userService.idOf(user), input);
	}

	@GetMapping("/{slug}")
	public CircleInfo showCircle(@AuthenticationPrincipal OidcUser user, @PathVariable String slug) {
		return this.circleService.show(slug, this.userService.idOf(user));
	}

	@PutMapping("/{slug}")
	public CircleInfo updateCircle(@AuthenticationPrincipal OidcUser user, @PathVariable String slug, @RequestBody CircleUpdate input) {
		return this.circleService.update(slug, this.userService.idOf(user), input);
	}

}
