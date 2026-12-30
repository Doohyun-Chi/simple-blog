package com.simpleblog.component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.simpleblog.entity.PostInlineComment;

/**
 * The comment links of a post body, {@code <a href="{base}/comment/{anchor-key}">text</a>}. A root comment's text is found in the body as
 * plain text (no markup, no line break), and it identifies one place only when it occurs once outside every comment link, or at the
 * position the client gave.
 */
public final class CommentAnchors {

	private static final Pattern LINK = Pattern.compile("<a href=\"([^\"]*)/comment/([A-Za-z0-9_-]+)\">(.*?)</a>", Pattern.DOTALL);

	private CommentAnchors() {
	}

	/** The result of {@link #keep}: the body, and the anchor keys of the roots whose links it still has. */
	public record Kept(String content, Set<String> present) {
	}

	/** The place of the text in the body: at {@code position} when given, else the only place; empty when there is no such place. */
	public static Optional<Integer> locate(String content, String text, Integer position) {
		if (!isPlain(text)) {
			return Optional.empty();
		}
		List<Integer> places = placesOf(content, text);
		if (position != null) {
			return places.contains(position) ? Optional.of(position) : Optional.empty();
		}
		return places.size() == 1 ? Optional.of(places.get(0)) : Optional.empty();
	}

	/** The body with the text at {@code at} made into the comment link {@code url}. */
	/** The keys of the comment links of the content, in the order they come in it. */
	public static List<String> keysInOrder(String content) {
		List<String> keys = new ArrayList<>();
		Matcher matcher = LINK.matcher(content);
		while (matcher.find()) {
			keys.add(matcher.group(2));
		}
		return keys;
	}

	public static String wrap(String content, int at, String text, String url) {
		return content.substring(0, at) + "<a href=\"" + url + "\">" + text + "</a>" + content.substring(at + text.length());
	}

	/**
	 * Keeps the comment links of the body in step with the roots of the post: a link to a root is kept the first time it appears, any
	 * other link is unwrapped to its text, and a root whose link is gone is linked again where its text occurs once.
	 */
	public static Kept keep(String content, List<PostInlineComment> roots, Function<String, String> urlOf) {
		Set<String> keys = new HashSet<>();
		roots.stream().map(PostInlineComment::anchorKey).filter(key -> key != null).forEach(keys::add);
		Set<String> present = new HashSet<>();
		String unwrapped = keepLinks(content, keys, present);
		return new Kept(restoreLinks(unwrapped, roots, present, urlOf), present);
	}

	private static boolean isPlain(String text) {
		return text != null && !text.isEmpty() && text.indexOf('\n') < 0 && text.indexOf('\r') < 0 && text.indexOf('<') < 0
				&& text.indexOf('>') < 0;
	}

	private static List<Integer> placesOf(String content, String text) {
		List<int[]> links = linkSpans(content);
		List<Integer> places = new ArrayList<>();
		for (int at = content.indexOf(text); at >= 0; at = content.indexOf(text, at + 1)) {
			if (!insideAny(links, at)) {
				places.add(at);
			}
		}
		return places;
	}

	private static List<int[]> linkSpans(String content) {
		List<int[]> spans = new ArrayList<>();
		Matcher matcher = LINK.matcher(content);
		while (matcher.find()) {
			spans.add(new int[] { matcher.start(), matcher.end() });
		}
		return spans;
	}

	private static boolean insideAny(List<int[]> spans, int at) {
		return spans.stream().anyMatch((span) -> span[0] <= at && at < span[1]);
	}

	private static String keepLinks(String content, Set<String> keys, Set<String> present) {
		Matcher matcher = LINK.matcher(content);
		StringBuilder out = new StringBuilder();
		while (matcher.find()) {
			boolean keep = keys.contains(matcher.group(2)) && present.add(matcher.group(2));
			matcher.appendReplacement(out, Matcher.quoteReplacement(keep ? matcher.group() : matcher.group(3)));
		}
		matcher.appendTail(out);
		return out.toString();
	}

	private static String restoreLinks(String content, List<PostInlineComment> roots, Set<String> present, Function<String, String> urlOf) {
		String result = content;
		for (PostInlineComment root : roots) {
			if (root.anchorKey() == null || present.contains(root.anchorKey())) {
				continue;
			}
			Optional<Integer> at = locate(result, root.anchorText(), null);
			if (at.isPresent()) {
				result = wrap(result, at.get(), root.anchorText(), urlOf.apply(root.anchorKey()));
				present.add(root.anchorKey());
			}
		}
		return result;
	}

}
