package com.simpleblog.service;

import java.util.Objects;
import java.util.Optional;

import com.simpleblog.component.PostExcerpt;
import com.simpleblog.component.SlugEncoder;
import com.simpleblog.component.ViewLinks;
import com.simpleblog.dto.ShareTags;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.exception.PostNotFoundException;
import com.simpleblog.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The tags of a link preview for a published post or page; a template has none. The description and the image are what the post
 * processing kept, the same as the cards show: a post not processed yet has no description, and the default image.
 */
@Service
public class ShareService {

	static final String FALLBACK_IMAGE = "/realizing-future.jpg";

	private final PostRepository postRepository;

	private final SlugEncoder slugEncoder;

	private final PostExcerpt excerpt;

	private final ViewLinks viewLinks;

	public ShareService(PostRepository postRepository, SlugEncoder slugEncoder, PostExcerpt excerpt, ViewLinks viewLinks) {
		this.postRepository = postRepository;
		this.slugEncoder = slugEncoder;
		this.excerpt = excerpt;
		this.viewLinks = viewLinks;
	}

	/**
	 * The tags for the row with this slug, as readers see it. {@code backendOrigin} is where this server is reached: it
	 * completes a relative image source, and stands in for the frontend when none is configured (same origin).
	 */
	@Transactional(readOnly = true)
	public ShareTags shareOfPost(String slug, String backendOrigin) {
		Post post = this.postRepository.post(this.slugEncoder.encode(slug))
			.filter(ShareService::shareable)
			.orElseThrow(() -> new PostNotFoundException(slug));
		String frontend = this.viewLinks.frontendOrigin(backendOrigin);
		String image = Optional.ofNullable(this.excerpt.absoluteOf(post.thumbnailUrl(), backendOrigin)).orElse(frontend + FALLBACK_IMAGE);
		String url = frontend + this.viewLinks.pathOf(post.type(), post.slug());
		return new ShareTags(post.title(), Objects.requireNonNullElse(post.postSummary(), ""), image, url);
	}

	/**
	 * Only a published row of a type that is shared has a share page, so a draft or a private post never shows its title or
	 * text, and a template never has one.
	 */
	private static boolean shareable(Post post) {
		return post.status() == PostStatus.PUBLISH && post.type().shareable();
	}

}
