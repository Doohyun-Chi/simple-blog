package com.simpleblog.controller;

import com.simpleblog.dto.NotificationCount;
import com.simpleblog.dto.NotificationListView;
import com.simpleblog.dto.NotificationUpdate;
import com.simpleblog.dto.NotificationView;
import com.simpleblog.service.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The notifications of the signed-in user, see {@link NotificationService}. Every path needs the session. */
@RestController
@RequestMapping("/public/api/v1/notifications")
public class NotificationController {

	private final NotificationService notifications;

	public NotificationController(NotificationService notifications) {
		this.notifications = notifications;
	}

	@GetMapping("/unread-count")
	public NotificationCount unreadCount() {
		return this.notifications.unreadCount();
	}

	@GetMapping
	public NotificationListView list(@RequestParam(defaultValue = "false") boolean unread,
			@RequestParam(required = false) Integer limit, @RequestParam(required = false) Integer offset) {
		return this.notifications.list(unread, limit, offset);
	}

	@GetMapping("/{id}")
	public NotificationView get(@PathVariable long id) {
		return this.notifications.get(id);
	}

	@PutMapping("/{id}")
	public NotificationView update(@PathVariable long id, @RequestBody NotificationUpdate update) {
		return this.notifications.update(id, update.read());
	}

}
