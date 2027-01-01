package com.simpleblog.controller;

import com.simpleblog.component.DecisionAccess;
import com.simpleblog.component.DecisionDrafts;
import com.simpleblog.dto.McpDecisionEventListView;
import com.simpleblog.service.DecisionQueryService;
import com.simpleblog.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The read-only endpoint a Monitor script polls with the MCP key (mcpapispec.yaml): the same answer as the list_decision_events tool. */
@RestController
@RequestMapping("/mcp/v1/post/{slug}")
public class McpDecisionController {

	private final DecisionQueryService query;

	private final UserService users;

	private final DecisionAccess access;

	public McpDecisionController(DecisionQueryService query, UserService users, DecisionAccess access) {
		this.query = query;
		this.users = users;
		this.access = access;
	}

	@GetMapping("/decision-events")
	public McpDecisionEventListView eventsOf(@PathVariable("slug") String slug,
			@RequestParam(name = "after", required = false) String after) {
		return this.query.eventsOf(this.access.postIdOfSlug(slug), this.users.currentViewerId(), DecisionDrafts.cursorOf(after));
	}

}
