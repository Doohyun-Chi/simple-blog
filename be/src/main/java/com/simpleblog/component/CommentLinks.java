package com.simpleblog.component;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** The comment link of an anchor key: {@code {origin}/comment/{anchor-key}}, on the frontend's origin (see {@link ViewLinks}). */
@Component
public class CommentLinks {

	private final ViewLinks viewLinks;

	public CommentLinks(ViewLinks viewLinks) {
		this.viewLinks = viewLinks;
	}

	public String urlOf(String anchorKey) {
		String backend = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
		return this.viewLinks.frontendOrigin(backend) + "/comment/" + anchorKey;
	}

}
