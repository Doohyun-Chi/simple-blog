package com.simpleblog.component;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.simpleblog.repository.PostRepository;
import org.springframework.stereotype.Component;

/**
 * Whether a post or page, of any status, shows an internal image: its content holds the image's file URL. The URL must
 * end right after the slug, so one slug that begins another does not count as it.
 */
@Component
public class MediaUsage {

	/** The path of an internal image's file in be/apispec.yaml, before its slug. */
	private static final String FILE_PATH = "/public/api/v1/media/";

	/** An image's file URL in content, with its slug as the group. */
	private static final Pattern FILE_URL = Pattern.compile(Pattern.quote(FILE_PATH) + "([A-Za-z0-9_-]+)");

	private final PostRepository postRepository;

	private final LikePattern likePattern;

	public MediaUsage(PostRepository postRepository, LikePattern likePattern) {
		this.postRepository = postRepository;
		this.likePattern = likePattern;
	}

	/** The slugs of the images a content shows by their file URL, each once, in the order they first appear. */
	public List<String> listOfSlugs(String content) {
		return FILE_URL.matcher(content).results().map((match) -> match.group(1)).distinct().toList();
	}

	public boolean inUse(String slug) {
		Pattern fileUrl = fileUrlOf(slug);
		return this.postRepository.listOfContentsContaining(this.likePattern.containing(FILE_PATH + slug))
			.stream()
			.anyMatch((content) -> fileUrl.matcher(content).find());
	}

	/** The content with every file URL of the image with {@code slug} changed to the one of the image with {@code newSlug}. */
	public String replaced(String content, String slug, String newSlug) {
		return fileUrlOf(slug).matcher(content).replaceAll(Matcher.quoteReplacement(FILE_PATH + newSlug));
	}

	/** The file URL of the image with this slug, ending right after the slug. */
	private static Pattern fileUrlOf(String slug) {
		return Pattern.compile(Pattern.quote(FILE_PATH + slug) + "(?![A-Za-z0-9_-])");
	}

}
