package com.simpleblog.controller;

import com.simpleblog.dto.CircleCoedit;
import com.simpleblog.dto.CircleCoeditInput;
import com.simpleblog.dto.CirclePostInput;
import com.simpleblog.dto.PostList;
import com.simpleblog.dto.PostListView;
import com.simpleblog.dto.PostSummary;
import com.simpleblog.service.CirclePostService;
import com.simpleblog.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.bind.annotation.RestController;

/** The posts listed in a circle, as in be/apispec.yaml. Every endpoint needs a signed-in user. */
@RestController
@RequestMapping("/public/api/v1/circles/{slug}/posts")
public class CirclePostController {

	private final CirclePostService postService;

	private final UserService userService;

	public CirclePostController(CirclePostService postService, UserService userService) {
		this.postService = postService;
		this.userService = userService;
	}

	@GetMapping
	public PostList listOfCirclePosts(@AuthenticationPrincipal OidcUser user, @PathVariable String slug,
			@RequestParam(required = false) Integer limit, @RequestParam(defaultValue = "0") int offset,
			@RequestParam(defaultValue = "list") String view) {
		String origin = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
		return this.postService.listOfCirclePosts(slug, this.userService.idOf(user), limit, offset, PostListView.of(view), origin);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public PostSummary createCirclePost(@AuthenticationPrincipal OidcUser user, @PathVariable String slug,
			@RequestBody CirclePostInput input) {
		return this.postService.publish(slug, this.userService.idOf(user), input);
	}

	@PutMapping("/{postId}")
	public CircleCoedit setCircleCoedit(@AuthenticationPrincipal OidcUser user, @PathVariable String slug, @PathVariable long postId,
			@RequestBody CircleCoeditInput input) {
		return this.postService.setCoedit(slug, this.userService.idOf(user), postId, input);
	}

	@DeleteMapping("/{postId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteCirclePost(@AuthenticationPrincipal OidcUser user, @PathVariable String slug, @PathVariable long postId) {
		this.postService.unlink(slug, this.userService.idOf(user), postId);
	}

}
