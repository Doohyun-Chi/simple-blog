package com.simpleblog.component;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/**
 * The tags of a {@code tb_post.hash_tags} text, by the rule the frontend's {@code hashTagsOf} follows too: the text is split by
 * commas or whitespace, the leading {@code #} of a token is dropped, and an empty token is dropped. Two spellings that differ in case
 * are the same tag: the first spelling is kept as the word, the lower case of the word (the {@code Locale.ROOT} one) is the key.
 */
@Component
public class HashTagTokens {

	private static final Pattern SEPARATORS = Pattern.compile("[,\\s]+", Pattern.UNICODE_CHARACTER_CLASS);

	/** The tags of the text by key, each with the spelling first met, in the order of the text; none for a null or blank text. */
	public Map<String, String> tagsOf(String hashTags) {
		Map<String, String> tags = new LinkedHashMap<>();
		if (hashTags == null) {
			return tags;
		}
		for (String token : SEPARATORS.split(hashTags)) {
			String word = token.replaceFirst("^#+", "");
			if (!word.isEmpty()) {
				tags.putIfAbsent(keyOf(word), word);
			}
		}
		return tags;
	}

	/** The key of a word, the lower case of it. */
	public String keyOf(String word) {
		return word.toLowerCase(Locale.ROOT);
	}

}
