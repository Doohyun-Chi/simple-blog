package com.simpleblog.controller;

import com.simpleblog.dto.HashtagList;
import com.simpleblog.dto.HashtagRebuild;
import com.simpleblog.service.HashTagService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The tag cloud and the rebuild of the tags. See be/apispec.yaml. The rebuild is reached only from the server itself (InternalAccessFilter). */
@RestController
public class HashTagController {

	private final HashTagService hashTagService;

	public HashTagController(HashTagService hashTagService) {
		this.hashTagService = hashTagService;
	}

	@GetMapping("/public/api/v1/hashtags")
	public HashtagList listOfHashtags(@RequestParam(required = false) Integer limit) {
		return this.hashTagService.listOfHashtags(limit);
	}

	@PutMapping("/internal/api/v1/hashtags")
	public HashtagRebuild rebuildHashtags() {
		return this.hashTagService.rebuild();
	}

}
