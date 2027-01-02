package com.simpleblog;

import static org.assertj.core.api.Assertions.assertThat;

import com.simpleblog.component.MarkdownText;
import org.junit.jupiter.api.Test;

/** The one escape of the notification messages: a name cannot make a link, an entity or a new line (architecture-for-notification, #15). */
class MarkdownTextTests {

	@Test
	void aHostNameKeepsItsDotsAsText() {
		assertThat(MarkdownText.escape("www.evil.com")).isEqualTo("www\\.evil\\.com");
	}

	@Test
	void aLinkIsNotMadeFromABracketedName() {
		assertThat(MarkdownText.escape("[x](https://evil.com)")).isEqualTo("\\[x\\]\\(https://evil\\.com\\)");
	}

	@Test
	void anEntityIsNotMadeFromAnAmpersand() {
		assertThat(MarkdownText.escape("&copy;")).isEqualTo("\\&copy;");
	}

	@Test
	void aLineBreakIsFoldedIntoASpace() {
		assertThat(MarkdownText.escape("first\r\n  second")).isEqualTo("first second");
	}

	@Test
	void nullReadsAsEmpty() {
		assertThat(MarkdownText.escape(null)).isEmpty();
	}

}
