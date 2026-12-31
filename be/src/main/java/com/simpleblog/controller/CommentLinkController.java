package com.simpleblog.controller;

import com.simpleblog.dto.CommentLocation;
import com.simpleblog.service.InlineCommentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Where a comment link of a body leads (be/apispec.yaml, locateComment): the post and the thread of the comment. */
@RestController
@RequestMapping("/public/api/v1/comments/{anchorKey}")
public class CommentLinkController {

	private final InlineCommentService commentService;

	public CommentLinkController(InlineCommentService commentService) {
		this.commentService = commentService;
	}

	@GetMapping
	public CommentLocation locate(@PathVariable String anchorKey) {
		return this.commentService.locate(anchorKey);
	}

}
