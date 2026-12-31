package com.simpleblog.controller;

import com.simpleblog.dto.PostBody;
import com.simpleblog.dto.PostCopyInput;
import com.simpleblog.dto.PostMoveInput;
import com.simpleblog.dto.PostSummary;
import com.simpleblog.service.CirclePostCopier;
import com.simpleblog.service.CirclePostMover;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Moving a post to another circle (be/apispec.yaml, movePost). Every endpoint needs a signed-in user. */
@RestController
@RequestMapping("/public/api/v1/post/{slug}")
public class PostCircleController {

	private final CirclePostMover mover;

	private final CirclePostCopier copier;

	public PostCircleController(CirclePostMover mover, CirclePostCopier copier) {
		this.mover = mover;
		this.copier = copier;
	}

	@PutMapping("/circle")
	public PostBody movePost(@PathVariable String slug, @RequestBody PostMoveInput input) {
		return this.mover.move(slug, input);
	}

	@PostMapping("/copies")
	@ResponseStatus(HttpStatus.CREATED)
	public PostSummary createPostCopy(@PathVariable String slug, @RequestBody PostCopyInput input) {
		return this.copier.copy(slug, input);
	}

}
