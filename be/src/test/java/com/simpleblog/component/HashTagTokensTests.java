package com.simpleblog.component;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HashTagTokensTests {

	private final HashTagTokens tokens = new HashTagTokens();

	@Test
	void splitsByCommasAndWhitespaceAndDropsTheLeadingHashAndEmptyTokens() {
		Map<String, String> tags = this.tokens.tagsOf(" #java,, spring\t##boot \n,#, 한글　태그 ");
		assertThat(tags.values()).containsExactly("java", "spring", "boot", "한글", "태그");
	}

	@Test
	void treatsTheSpellingsOfADifferentCaseAsOneTagAndKeepsTheFirstSpelling() {
		Map<String, String> tags = this.tokens.tagsOf("Java, JAVA java Spring");
		assertThat(tags).containsExactly(Map.entry("java", "Java"), Map.entry("spring", "Spring"));
	}

	@Test
	void keepsAHashInsideAToken() {
		assertThat(this.tokens.tagsOf("c#,f#").values()).containsExactly("c#", "f#");
	}

	@Test
	void keysTheWordByTheRootLocale() {
		assertThat(this.tokens.keyOf("TITLE")).isEqualTo("title");
		assertThat(this.tokens.keyOf("İ")).isEqualTo("i̇");
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "  ", ",", "#", " # , ## " })
	void findsNoTagInATextWithoutTokens(String text) {
		assertThat(this.tokens.tagsOf(text)).isEmpty();
	}

	@Test
	void findsNoTagInNull() {
		assertThat(this.tokens.tagsOf(null)).isEmpty();
	}

}
