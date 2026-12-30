package com.simpleblog.controller;

import java.time.LocalDate;

import com.simpleblog.dto.AuditLogList;
import com.simpleblog.dto.AuditLogQuery;
import com.simpleblog.entity.AuditAction;
import com.simpleblog.service.CircleAuditService;
import com.simpleblog.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/public/api/v1/circles/{slug}")
public class CircleAuditController {

	private final CircleAuditService auditService;

	private final UserService userService;

	public CircleAuditController(CircleAuditService auditService, UserService userService) {
		this.auditService = auditService;
		this.userService = userService;
	}

	@GetMapping("/audit-logs")
	public AuditLogList listOfCircleAuditLogs(@AuthenticationPrincipal OidcUser user, @PathVariable String slug,
			@RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to,
			@RequestParam(required = false) AuditAction action, @RequestParam(required = false) Integer limit,
			@RequestParam(defaultValue = "0") int offset) {
		AuditLogQuery query = new AuditLogQuery(from, to, action, limit, offset);
		return this.auditService.listOfAuditLogs(slug, this.userService.idOf(user), query);
	}

}
