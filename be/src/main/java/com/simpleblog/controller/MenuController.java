package com.simpleblog.controller;

import com.simpleblog.dto.MenuList;
import com.simpleblog.service.MenuService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The header menu of be/apispec.yaml. Open to everyone; the answer depends on the session, so it is never cached. */
@RestController
public class MenuController {

	private final MenuService menuService;

	public MenuController(MenuService menuService) {
		this.menuService = menuService;
	}

	@GetMapping("/public/api/v1/menus")
	public MenuList listOfMenus(@AuthenticationPrincipal OidcUser user) {
		return this.menuService.listOfMenus(user);
	}

}
