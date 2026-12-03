package com.simpleblog.controller;

import com.simpleblog.dto.HighlightList;
import com.simpleblog.service.HighlightService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** The highlights of the front page. See be/apispec.yaml. */
@RestController
@RequestMapping("/public/api/v1")
public class HighlightController {

	private final HighlightService highlightService;

	public HighlightController(HighlightService highlightService) {
		this.highlightService = highlightService;
	}

	@GetMapping("/highlights")
	public HighlightList listOfHighlights(@RequestParam(required = false) Integer limit) {
		String origin = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
		return this.highlightService.listOfHighlights(this.highlightService.limitOf(limit), origin);
	}

}
