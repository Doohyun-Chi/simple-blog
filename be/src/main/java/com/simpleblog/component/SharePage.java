package com.simpleblog.component;

import java.util.Map;

import com.simpleblog.dto.ShareTags;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/**
 * The HTML page link-preview crawlers read: the tags in the head and, for a person who lands on it, a link to the post
 * view that a script follows at once. The page is the template templates/share.html, whose {{title}}, {{description}},
 * {{image}} and {{url}} holders are filled with the HTML-escaped values. There is no {@code og:url} in it: crawlers take it as
 * the canonical address and read the tags from there, which for a post view URL is the frontend's page without any.
 */
@Component
public class SharePage {

	private static final String TEMPLATE_PATH = "templates/share.html";

	private final String template;

	public SharePage() {
		this.template = TemplateHolders.load(TEMPLATE_PATH);
	}

	public String render(ShareTags tags) {
		Map<String, String> values = Map.of("title", tags.title(),
									"description", tags.description(),
									"image", tags.image(),
									"url", tags.url());
		return TemplateHolders.fill(this.template, values, HtmlUtils::htmlEscape);
	}

}
