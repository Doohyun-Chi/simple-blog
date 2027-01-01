package com.simpleblog.controller;

import com.simpleblog.component.DecisionAccess;
import com.simpleblog.component.DecisionDrafts;
import com.simpleblog.dto.DecisionInput;
import com.simpleblog.dto.DecisionIssueInput;
import com.simpleblog.dto.DecisionIssueListView;
import com.simpleblog.dto.DecisionIssueView;
import com.simpleblog.dto.DecisionStatusInput;
import com.simpleblog.dto.DecisionWriteView;
import com.simpleblog.dto.IntegrationActivityView;
import com.simpleblog.entity.DecisionActor;
import com.simpleblog.service.DecisionQueryService;
import com.simpleblog.service.DecisionWriteService;
import com.simpleblog.service.DecisionWriteService.StatusChange;
import com.simpleblog.service.UserService;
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

/** The architecture decisions of a post for the screen (be/apispec.yaml). Rights are checked by the services; every write is by a person. */
@RestController
@RequestMapping("/public/api/v1/post/{slug}")
public class DecisionController {

	private final DecisionQueryService query;

	private final DecisionWriteService write;

	private final UserService users;

	private final DecisionAccess access;

	public DecisionController(DecisionQueryService query, DecisionWriteService write, UserService users, DecisionAccess access) {
		this.query = query;
		this.write = write;
		this.users = users;
		this.access = access;
	}

	@GetMapping("/decision-issues")
	public DecisionIssueListView listOf(@PathVariable("slug") String slug, @RequestParam(name = "after", required = false) String after) {
		return this.query.listOf(this.access.postIdOfSlug(slug), this.users.currentViewerId(), DecisionDrafts.cursorOf(after));
	}

	@PostMapping("/decision-issues")
	@ResponseStatus(HttpStatus.CREATED)
	public DecisionIssueView raise(@PathVariable("slug") String slug, @RequestBody DecisionIssueInput body) {
		long writer = this.users.currentWriterId();
		long postId = this.access.postIdOfSlug(slug);
		DecisionWriteView done = this.write.raise(postId, body.question(), DecisionActor.person(writer));
		return this.query.issueOf(postId, writer, done.issueId());
	}

	@PostMapping("/decision-issues/{issueId}/decisions")
	@ResponseStatus(HttpStatus.CREATED)
	public DecisionIssueView addDecision(@PathVariable("slug") String slug, @PathVariable("issueId") long issueId,
			@RequestBody DecisionInput body) {
		long writer = this.users.currentWriterId();
		long postId = this.access.postIdOfSlug(slug);
		DecisionWriteView done = this.write.addDecision(postId, issueId, (post) -> DecisionDrafts.person(body, post),
				DecisionActor.person(writer));
		return this.query.issueOf(postId, writer, done.issueId());
	}

	@PutMapping("/decision-issues/{issueId}/decisions/{decisionId}/status")
	public DecisionIssueView changeStatus(@PathVariable("slug") String slug, @PathVariable("issueId") long issueId,
			@PathVariable("decisionId") long decisionId, @RequestBody DecisionStatusInput body) {
		long writer = this.users.currentWriterId();
		long postId = this.access.postIdOfSlug(slug);
		StatusChange change = StatusChange.of(body.currentStatus(), body.status(), body.replacement());
		DecisionWriteView done = this.write.changeStatus(postId, issueId, decisionId, change, DecisionActor.person(writer));
		return this.query.issueOf(postId, writer, done.issueId());
	}

	@GetMapping("/integration-activity")
	public IntegrationActivityView activityOf(@PathVariable("slug") String slug) {
		return this.query.activityOf(this.access.postIdOfSlug(slug), this.users.currentViewerId());
	}

}
