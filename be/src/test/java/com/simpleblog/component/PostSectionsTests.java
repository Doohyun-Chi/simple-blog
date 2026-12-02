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

	@Test
	void parsesModes() {
		assertThat(SectionMode.of("replace")).isEqualTo(SectionMode.REPLACE);
		assertThat(SectionMode.of("append").code()).isEqualTo("append");
		assertThatThrownBy(() -> SectionMode.of("insert")).isInstanceOf(com.simpleblog.exception.McpException.class);
	}

}
