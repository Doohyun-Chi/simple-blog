package com.simpleblog.controller;

import com.simpleblog.dto.PostHistory;
import com.simpleblog.dto.PostHistoryVersion;
import com.simpleblog.service.PostHistoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/public/api/v1/post/{slug}/history")
public class PostHistoryController {

	private final PostHistoryService historyService;

	public PostHistoryController(PostHistoryService historyService) {
		this.historyService = historyService;
	}

	@GetMapping
	public PostHistory postHistory(@PathVariable String slug) {
		return this.historyService.history(slug);
	}

	@GetMapping("/{version}")
	public PostHistoryVersion postHistoryVersion(@PathVariable String slug, @PathVariable long version) {
		return this.historyService.historyVersion(slug, version);
	}

}
