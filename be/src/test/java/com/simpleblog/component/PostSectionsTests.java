package com.simpleblog.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.simpleblog.exception.McpToolException;
import org.junit.jupiter.api.Test;

class PostSectionsTests {

	private static final String POST = "# Title\n\nintro\n\n## A\n\na body\n\n### A1\n\nsub\n\n## B\n\nb body\n";

	@Test
	void listsTheSectionsWithTheirSubsectionsAndLengths() {
		PostSections sections = new PostSections(POST);
		assertThat(sections.listOfHeadings()).containsExactly("# Title", "## A", "### A1", "## B");
		assertThat(sections.sections()).extracting(PostSections.Section::level).containsExactly(1, 2, 3, 2);
		assertThat(sections.textOf(sections.named("## A"))).isEqualTo("## A\n\na body\n\n### A1\n\nsub\n\n");
		assertThat(sections.named("## A").length()).isEqualTo(27);
		assertThat(sections.textOf(sections.named("# Title"))).isEqualTo(POST);
		assertThat(sections.textOf(sections.named("## B"))).isEqualTo("## B\n\nb body\n");
	}

	@Test
	void namesAHeadingAsWrittenWithoutTrailingWhitespace() {
		PostSections sections = new PostSections("## Over  \n\n### Over\n\n## Over ##\n");
		assertThat(sections.listOfHeadings()).containsExactly("## Over", "### Over", "## Over ##");
		assertThat(sections.named("### Over").level()).isEqualTo(3);
	}

	@Test
	void ignoresWhatIsNotAnAtxHeadingAtColumnZero() {
		String content = "#nospace\n #indented\n####### seven\n#\n# \nSetext\n======\n## real\n";
		assertThat(new PostSections(content).listOfHeadings()).containsExactly("## real");
	}

	@Test
	void ignoresHeadingsInFencedBlocks() {
		String content = "## A\n```mermaid\n# not\n## not\n```\n~~~\n## also not\n~~~\n````\n```\n## still in\n````\n## B\n";
		PostSections sections = new PostSections(content);
		assertThat(sections.listOfHeadings()).containsExactly("## A", "## B");
		assertThat(sections.textOf(sections.named("## A"))).endsWith("````\n");
	}

	@Test
	void anUnclosedFenceHidesTheHeadingsAfterIt() {
		assertThat(new PostSections("## A\n```\n## B\n").listOfHeadings()).containsExactly("## A");
	}

	@Test
	void refusesANameThatNoHeadingOrSeveralHeadingsHave() {
		PostSections sections = new PostSections("## A\n\n## A\n\n## B\n");
		assertThatThrownBy(() -> sections.named("## C")).isInstanceOf(McpToolException.class)
			.hasMessageContaining("No heading is named '## C'")
			.hasMessageContaining("'## A', '## A', '## B'");
		assertThatThrownBy(() -> sections.named("## A")).isInstanceOf(McpToolException.class)
			.hasMessageContaining("More than one heading is named '## A'");
		assertThatThrownBy(() -> sections.named("A")).isInstanceOf(McpToolException.class);
	}

	@Test
	void hasNoSectionsWithoutAHeading() {
		PostSections sections = new PostSections("<p>from WordPress</p>\n<h2>x</h2>");
		assertThat(sections.sections()).isEmpty();
		assertThatThrownBy(() -> sections.named("## x")).isInstanceOf(McpToolException.class).hasMessageContaining("update_post");
		assertThat(new PostSections("").sections()).isEmpty();
	}

	@Test
	void replacesTheBodyAndKeepsTheHeadingAndTheBlankLinesAfterIt() {
		PostSections sections = new PostSections(POST);
		assertThat(sections.replaced(sections.named("## B"), "\nnew\n\n"))
			.isEqualTo("# Title\n\nintro\n\n## A\n\na body\n\n### A1\n\nsub\n\n## B\n\nnew\n");
		assertThat(sections.replaced(sections.named("### A1"), "x")).isEqualTo(
				"# Title\n\nintro\n\n## A\n\na body\n\n### A1\nx\n\n## B\n\nb body\n");
	}

	@Test
	void replacingASectionWithSubsectionsKeepsTheirHeadings() {
		PostSections sections = new PostSections(POST);
		assertThat(sections.replaced(sections.named("## A"), "\nnew\n\n### A1\n\nnew sub"))
			.isEqualTo("# Title\n\nintro\n\n## A\n\nnew\n\n### A1\n\nnew sub\n\n## B\n\nb body\n");
	}

	@Test
	void replacingWithNothingLeavesTheHeading() {
		PostSections sections = new PostSections("## A\n\nbody\n\n## B\n");
		assertThat(sections.replaced(sections.named("## A"), "")).isEqualTo("## A\n\n## B\n");
		assertThat(new PostSections("## A").replaced(new PostSections("## A").named("## A"), "x")).isEqualTo("## A\nx");
	}

	@Test
	void appendsAfterTheLastNonBlankLineAfterTheSubsections() {
		PostSections sections = new PostSections(POST);
		assertThat(sections.appended(sections.named("## A"), "more\n"))
			.isEqualTo("# Title\n\nintro\n\n## A\n\na body\n\n### A1\n\nsub\nmore\n\n## B\n\nb body\n");
		assertThat(sections.appended(sections.named("## B"), "tail"))
			.isEqualTo("# Title\n\nintro\n\n## A\n\na body\n\n### A1\n\nsub\n\n## B\n\nb body\ntail\n");
	}

	@Test
	void appendsARowToATableThatEndsTheSectionAndToASectionWithoutALineBreak() {
		String table = "## Log\n\n| a | b |\n| - | - |\n| 1 | 2 |\n\n## Next\n";
		PostSections sections = new PostSections(table);
		assertThat(sections.appended(sections.named("## Log"), "| 3 | 4 |"))
			.isEqualTo("## Log\n\n| a | b |\n| - | - |\n| 1 | 2 |\n| 3 | 4 |\n\n## Next\n");
		PostSections bare = new PostSections("## A");
		assertThat(bare.appended(bare.named("## A"), "x")).isEqualTo("## A\nx");
	}

	@Test
	void keepsTheLineBreaksOfAContentWithCrLf() {
		PostSections sections = new PostSections("## A\r\n\r\nbody\r\n\r\n## B\r\n");
		assertThat(sections.listOfHeadings()).containsExactly("## A", "## B");
		assertThat(sections.textOf(sections.named("## A"))).isEqualTo("## A\r\n\r\nbody\r\n\r\n");
		assertThat(sections.appended(sections.named("## A"), "x\ny")).isEqualTo("## A\r\n\r\nbody\r\nx\r\ny\r\n\r\n## B\r\n");
		assertThat(sections.replaced(sections.named("## B"), "z\ny")).isEqualTo("## A\r\n\r\nbody\r\n\r\n## B\r\nz\r\ny\r\n");
	}

	private static String edited(String content, String heading, SectionMode mode, String body, String newHeading) {
		PostSections sections = new PostSections(content);
		return sections.edited(sections.named(heading), mode, body, newHeading);
	}

	@Test
	void renamesTheHeadingLineOnlyAndKeepsTheRest() {
		assertThat(edited(POST, "## A", SectionMode.APPEND, "more", "## Alpha  "))
			.isEqualTo("# Title\n\nintro\n\n## Alpha\n\na body\n\n### A1\n\nsub\nmore\n\n## B\n\nb body\n");
		assertThat(edited("## A  \r\n\r\nx\r\n", "## A", SectionMode.REPLACE, "x", "## B")).isEqualTo("## B\r\nx\r\n");
		assertThat(edited(POST, "### A1", SectionMode.REPLACE, "sub", "### Other"))
			.isEqualTo("# Title\n\nintro\n\n## A\n\na body\n\n### Other\nsub\n\n## B\n\nb body\n");
		assertThat(edited(POST, "## B", SectionMode.APPEND, "x", "## B")).isEqualTo(POST.replace("b body\n", "b body\nx\n"));
	}

	@Test
	void refusesANewHeadingOfAnotherLevelOfAnotherShapeOrOfAnotherHeadingsName() {
		assertThatThrownBy(() -> edited(POST, "## A", SectionMode.APPEND, "x", "### A")).hasMessageContaining("level of the section");
		assertThatThrownBy(() -> edited(POST, "## A", SectionMode.APPEND, "x", "# A")).hasMessageContaining("level of the section");
		assertThatThrownBy(() -> edited(POST, "## A", SectionMode.APPEND, "x", "A")).hasMessageContaining("level of the section");
		assertThatThrownBy(() -> edited(POST, "## A", SectionMode.APPEND, "x", "")).hasMessageContaining("level of the section");
		assertThatThrownBy(() -> edited(POST, "## A", SectionMode.APPEND, "x", "## X\n\ntext")).hasMessageContaining("level of the section");
		assertThatThrownBy(() -> edited(POST, "## A", SectionMode.APPEND, "x", " ## X")).hasMessageContaining("level of the section");
		assertThatThrownBy(() -> edited(POST, "## A", SectionMode.APPEND, "x", "## B")).hasMessageContaining("'## B' is already used");
	}

	@Test
	void changesTheSubsectionsWithHeadingsDeeperThanTheSection() {
		assertThat(edited(POST, "## A", SectionMode.REPLACE, "\n### X\n\n#### Y\n\n### Z\n", null))
			.isEqualTo("# Title\n\nintro\n\n## A\n\n### X\n\n#### Y\n\n### Z\n\n## B\n\nb body\n");
		assertThat(edited(POST, "## A", SectionMode.REPLACE, "no subsection", null)).isEqualTo("# Title\n\nintro\n\n## A\nno subsection\n\n## B\n\nb body\n");
		assertThat(edited(POST, "## B", SectionMode.APPEND, "### New\n\nz", "## C"))
			.isEqualTo("# Title\n\nintro\n\n## A\n\na body\n\n### A1\n\nsub\n\n## C\n\nb body\n### New\n\nz\n");
		assertThat(edited("# T\n\n## A\n\n## B\n", "# T", SectionMode.APPEND, "### Deep", null)).isEqualTo("# T\n\n## A\n\n## B\n### Deep\n");
	}

	@Test
	void refusesAContentWithAHeadingAtTheLevelOfTheSectionOrHigher() {
		assertThatThrownBy(() -> edited(POST, "## A", SectionMode.REPLACE, "x\n## C", null)).hasMessageContaining("'## C'")
			.hasMessageContaining("not deeper");
		assertThatThrownBy(() -> edited(POST, "## A", SectionMode.APPEND, "# C", null)).isInstanceOf(McpToolException.class);
		assertThatThrownBy(() -> edited(POST, "### A1", SectionMode.APPEND, "## C", null)).isInstanceOf(McpToolException.class);
		assertThatThrownBy(() -> edited(POST, "### A1", SectionMode.REPLACE, "x\n### C", null)).isInstanceOf(McpToolException.class);
	}

	@Test
	void refusesAHeadingNameThatAnotherHeadingHoldsOrThatTheEditGivesTwice() {
		String post = "## A\n\n### Notes\n\n## B\n\nb\n";
		assertThatThrownBy(() -> edited(post, "## B", SectionMode.APPEND, "### Notes\n\nx", null)).hasMessageContaining("'### Notes' is already used");
		assertThatThrownBy(() -> edited(post, "## B", SectionMode.REPLACE, "### N\n\n### N", null)).hasMessageContaining("'### N' is already used");
		assertThatThrownBy(() -> edited(post, "## B", SectionMode.REPLACE, "### N", "## A")).hasMessageContaining("'## A' is already used");
		assertThat(edited(post, "## B", SectionMode.APPEND, "#### Notes", null)).endsWith("b\n#### Notes\n");
	}

	@Test
	void keepsAllowingANameThatSeveralHeadingsAlreadyHeld() {
		String post = "## A\n\n### Notes\n\n## B\n\n### Notes\n\n## C\n";
		assertThat(edited(post, "## B", SectionMode.REPLACE, "\n### Notes\n\nnew", null)).isEqualTo("## A\n\n### Notes\n\n## B\n\n### Notes\n\nnew\n\n## C\n");
		assertThat(edited(post, "## C", SectionMode.APPEND, "x", "## D")).isEqualTo(post.replace("## C\n", "## D\nx\n"));
		assertThat(edited(post, "## C", SectionMode.APPEND, "### Notes", null)).endsWith("## C\n### Notes\n");
	}

	@Test
	void ignoresAHeadingInAFencedBlockOfTheContent() {
		String body = "```mermaid\n# not\n## not\n```";
		assertThat(edited(POST, "## B", SectionMode.REPLACE, body, null)).endsWith("## B\n" + body + "\n");
		assertThatThrownBy(() -> edited(POST, "## A", SectionMode.APPEND, "```\nopen", null)).hasMessageContaining("not closed");
	}

	@Test
	void parsesModes() {
		assertThat(SectionMode.of("replace")).isEqualTo(SectionMode.REPLACE);
		assertThat(SectionMode.of("append").code()).isEqualTo("append");
		assertThatThrownBy(() -> SectionMode.of("insert")).isInstanceOf(com.simpleblog.exception.McpException.class);
	}

}
