package com.simpleblog.dto;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.simpleblog.entity.MenuType;

/**
 * One entry of {@code menu.json}, the template of the header menu. It carries what the answer does not: the defaults of the
 * placeholders, the replacement of an item for a visitor without a session, and {@code signedIn}, which leaves the item out for a
 * visitor. See {@link MenuItem} for the answer.
 */
public record MenuTemplateItem(String icon, String label, MenuType type, String uri, String slug, List<MenuTemplateItem> collection,
		Boolean always, Boolean signedIn, @JsonProperty("default") Map<String, String> defaults, Anonymous anonymous) {

	/** What a visitor without a session sees in place of the item: its icon and label, and a sign-in of type login. */
	public record Anonymous(String icon, String label) {
	}

}
