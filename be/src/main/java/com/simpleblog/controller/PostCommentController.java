package com.simpleblog.controller;

import com.simpleblog.dto.Comment;
import com.simpleblog.dto.CommentCreation;
import com.simpleblog.dto.CommentInput;
import com.simpleblog.dto.CommentReplyInput;
import com.simpleblog.dto.CommentThreadList;
import com.simpleblog.dto.CommentUpdateInput;
import com.simpleblog.service.InlineCommentService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The inline comments of a circle post (be/apispec.yaml, Comments): the threads, a root comment, a reply, and resolving a thread. */
@RestController
@RequestMapping("/public/api/v1/post/{slug}/comments")
public class PostCommentController {

	private final InlineCommentService commentService;

	public PostCommentController(InlineCommentService commentService) {
		this.commentService = commentService;
	}

	@GetMapping
	public CommentThreadList threadsOf(@PathVariable String slug, @RequestParam(name = "resolved", required = false) Boolean resolved) {
		return this.commentService.threadsOf(slug, resolved);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public CommentCreation create(@PathVariable String slug, @RequestBody CommentInput input) {
		return this.commentService.create(slug, input);
	}

	@PutMapping("/{commentId}")
	public Comment resolve(@PathVariable String slug, @PathVariable long commentId, @RequestBody CommentUpdateInput input) {
		return this.commentService.resolve(slug, commentId, input);
	}

	@PostMapping("/{commentId}/replies")
	@ResponseStatus(HttpStatus.CREATED)
	public Comment reply(@PathVariable String slug, @PathVariable long commentId, @RequestBody CommentReplyInput input) {
		return this.commentService.reply(slug, commentId, input);
	}

}
