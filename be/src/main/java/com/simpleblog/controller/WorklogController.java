package com.simpleblog.controller;

import com.simpleblog.component.DecisionAccess;
import com.simpleblog.dto.WorklogListView;
import com.simpleblog.dto.WorklogStatusInput;
import com.simpleblog.dto.WorklogView;
import com.simpleblog.entity.DecisionActor;
import com.simpleblog.entity.WorklogStatus;
import com.simpleblog.exception.InvalidWorklogException;
import com.simpleblog.service.UserService;
import com.simpleblog.service.WorklogQueryService;
import com.simpleblog.service.WorklogWriteService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The worklogs of a post for the screen (be/apispec.yaml). Rights are checked by the services; a completion is a person's decision. */
@RestController
@RequestMapping("/public/api/v1/post/{slug}/worklogs")
public class WorklogController {

	private final WorklogQueryService query;

	private final WorklogWriteService write;

	private final UserService users;

	private final DecisionAccess access;

	public WorklogController(WorklogQueryService query, WorklogWriteService write, UserService users, DecisionAccess access) {
		this.query = query;
		this.write = write;
		this.users = users;
		this.access = access;
	}

	@GetMapping
	public WorklogListView listOf(@PathVariable("slug") String slug) {
		return this.query.listOf(this.access.postIdOfSlug(slug), this.users.currentViewerId());
	}

	@GetMapping("/{worklogId}")
	public WorklogView readOf(@PathVariable("slug") String slug, @PathVariable("worklogId") long worklogId) {
		return this.query.readOf(this.access.postIdOfSlug(slug), this.users.currentViewerId(), worklogId);
	}

	@PutMapping("/{worklogId}/status")
	public WorklogView complete(@PathVariable("slug") String slug, @PathVariable("worklogId") long worklogId,
			@RequestBody WorklogStatusInput body) {
		if (body == null || !WorklogStatus.COMPLETED.name().equals(body.status())) {
			throw new InvalidWorklogException("status must be COMPLETED");
		}
		long writer = this.users.currentWriterId();
		return this.write.complete(this.access.postIdOfSlug(slug), worklogId, DecisionActor.person(writer), null);
	}

}
