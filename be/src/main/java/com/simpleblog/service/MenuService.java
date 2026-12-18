package com.simpleblog.service;

import java.util.List;

import com.simpleblog.component.MenuResolver;
import com.simpleblog.component.MenuTemplate;
import com.simpleblog.dto.MenuList;
import com.simpleblog.dto.MenuTemplateItem;
import com.simpleblog.entity.UserSetting;
import com.simpleblog.repository.UserSettingRepository;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

/**
 * The header menu of be/apispec.yaml. The anonymous answer is resolved once, when the server starts, and kept in memory; a
 * signed-in user's answer is resolved from their personalization on each request.
 */
@Service
public class MenuService {

	private final List<MenuTemplateItem> template;

	private final MenuResolver resolver;

	private final UserService userService;

	private final UserSettingRepository settings;

	private final MenuList anonymousMenu;

	public MenuService(MenuTemplate menuTemplate, MenuResolver resolver, UserService userService, UserSettingRepository settings) {
		this.template = menuTemplate.items();
		this.resolver = resolver;
		this.userService = userService;
		this.settings = settings;
		this.anonymousMenu = new MenuList(resolver.resolve(this.template, null, true));
	}

	/** The menu for this requester; {@code user} is null for a visitor without a session. */
	public MenuList listOfMenus(OidcUser user) {
		if (user == null) {
			return this.anonymousMenu;
		}
		UserSetting setting = this.settings.findById(this.userService.idOf(user)).orElse(null);
		return new MenuList(this.resolver.resolve(this.template, setting, false));
	}

}
