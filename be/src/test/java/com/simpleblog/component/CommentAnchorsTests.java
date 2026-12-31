package com.simpleblog.component;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.simpleblog.entity.AuthorKind;
import com.simpleblog.entity.PostInlineComment;
import org.junit.jupiter.api.Test;

/** The comment links of a body (be/apispec.yaml, updatePost and createPostComment), with inline inputs only. */
class CommentAnchorsTests {

	private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 2, 0, 0);

	private static final String BASE = "https://blog.example.com";

	@Test
	void aTextOccurringOnceIsLocated() {
		assertThat(CommentAnchors.locate("alpha beta gamma", "beta", null)).contains(6);
	}

	@Test
	void aTextOccurringTwiceIdentifiesNoPlaceUnlessAPositionPicksOne() {
		assertThat(CommentAnchors.locate("beta and beta", "beta", null)).isEmpty();
		assertThat(CommentAnchors.locate("beta and beta", "beta", 9)).contains(9);
		assertThat(CommentAnchors.locate("beta and beta", "beta", 4)).isEmpty();
	}

	@Test
	void aTextInsideACommentLinkIsNotLocated() {
		String content = "see <a href=\"" + BASE + "/comment/k1\">beta</a> here";
		assertThat(CommentAnchors.locate(content, "beta", null)).isEmpty();
	}

	@Test
	void markupOrALineBreakIdentifiesNoPlace() {
		assertThat(CommentAnchors.locate("<p>beta</p>", "<p>beta", null)).isEmpty();
		assertThat(CommentAnchors.locate("beta\ngamma", "beta\ngamma", null)).isEmpty();
	}

	@Test
	void wrapMakesTheTextACommentLink() {
		assertThat(CommentAnchors.wrap("body 10", 0, "body", BASE + "/comment/k1"))
			.isEqualTo("<a href=\"" + BASE + "/comment/k1\">body</a> 10");
	}

	@Test
	void keepKeepsTheFirstLinkOfARootAndUnwrapsItsDuplicateAndAStrangerLink() {
		String content = "<a href=\"" + BASE + "/comment/k1\">one</a> and <a href=\"" + BASE + "/comment/k1\">one</a>"
				+ " and <a href=\"" + BASE + "/comment/zz\">two</a>";
		CommentAnchors.Kept kept = CommentAnchors.keep(content, List.of(root("k1", "one")), (key) -> BASE + "/comment/" + key);
		assertThat(kept.content()).isEqualTo("<a href=\"" + BASE + "/comment/k1\">one</a> and one and two");
		assertThat(kept.present()).containsExactly("k1");
	}

	@Test
	void keepRestoresTheLinkOfARootWhoseTextOccursOnce() {
		CommentAnchors.Kept kept = CommentAnchors.keep("the one text", List.of(root("k1", "one")), (key) -> BASE + "/comment/" + key);
		assertThat(kept.content()).isEqualTo("the <a href=\"" + BASE + "/comment/k1\">one</a> text");
		assertThat(kept.present()).containsExactly("k1");
	}

	@Test
	void keepLeavesOutARootWhoseTextIsGone() {
		CommentAnchors.Kept kept = CommentAnchors.keep("nothing here", List.of(root("k1", "one")), (key) -> BASE + "/comment/" + key);
		assertThat(kept.content()).isEqualTo("nothing here");
		assertThat(kept.present()).isEmpty();
	}

	private static PostInlineComment root(String key, String text) {
		return PostInlineComment.root(10L, key, text, AuthorKind.USER, 103L, "a comment", NOW);
	}

}
