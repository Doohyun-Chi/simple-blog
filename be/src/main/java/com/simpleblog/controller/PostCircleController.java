package com.simpleblog.controller;

import com.simpleblog.dto.PostBody;
import com.simpleblog.dto.PostMoveInput;
import com.simpleblog.service.CirclePostMover;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Moving a post to another circle (be/apispec.yaml, movePost). Every endpoint needs a signed-in user. */
@RestController
@RequestMapping("/public/api/v1/post/{slug}")
public class PostCircleController {

	private final CirclePostMover mover;

	public PostCircleController(CirclePostMover mover) {
		this.mover = mover;
	}

	@PutMapping("/circle")
	public PostBody movePost(@PathVariable String slug, @RequestBody PostMoveInput input) {
		return this.mover.move(slug, input);
	}

}
