package com.simpleblog.component;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MediaSlugTests {

	private final MediaSlug mediaSlug = new MediaSlug();

	@Test
	void namesTheCopyForATemplateAfterTheTemplate() {
		assertThat(this.mediaSlug.copiedForTemplate("diagram-a1", "Template-ADR")).isEqualTo("diagram-a1-by-template-adr");
	}

	@Test
	void namesTheCopyForAPostAfterThePartBeforeTheLastBy() {
		assertThat(this.mediaSlug.copiedForPost("diagram-by-me-by-template-adr", "New-Post")).isEqualTo("diagram-by-me-in-new-post");
		assertThat(this.mediaSlug.copiedForPost("diagram-a1", "new-post")).isEqualTo("diagram-a1-in-new-post");
	}

	@Test
	void cutsTheOriginalSlugSoTheCopyFitsTheLengthOfAChosenSlug() {
		String slug = this.mediaSlug.copiedForTemplate("a".repeat(95), "template-adr");
		assertThat(slug).hasSize(100).endsWith("-by-template-adr");
		assertThat(this.mediaSlug.copiedForPost("image", "p".repeat(150))).hasSize(100).startsWith("i-in-");
	}

	@Test
	void suffixesATakenSlug() {
		assertThat(this.mediaSlug.suffixed("diagram")).matches("diagram-[0-9a-f]{8}");
	}

}
