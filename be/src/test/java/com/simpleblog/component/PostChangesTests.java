package com.simpleblog.component;

import static org.assertj.core.api.Assertions.assertThat;

import com.simpleblog.component.PostChanges.Kind;
import org.junit.jupiter.api.Test;

class PostChangesTests {

	private static final String OLD = "# Title\n\n## A\n\na body\n\n### A1\n\nsub\n\n## B\n\nb body\n";

	@Test
	void findsNothingWhenTheContentIsTheSame() {
		PostChanges.Diff diff = PostChanges.between(OLD, OLD);
		assertThat(diff.structureChanged()).isFalse();
		assertThat(diff.changes()).isEmpty();
	}

	@Test
	void comparesEachSectionByItsOwnBodyWithoutItsSubsections() {
		// Only the body of ## A changes; its subsection ### A1 is the same and is not listed again under ## A.
		String current = OLD.replace("a body", "a new body");
		PostChanges.Diff diff = PostChanges.between(current, OLD);
		assertThat(diff.structureChanged()).isFalse();
		assertThat(diff.changes()).containsExactly(new PostChanges.Change("## A", Kind.CHANGED, "## A\n\na new body"));
	}

	@Test
	void changesAChangeInASubsectionOnlyForTheSubsection() {
		String current = OLD.replace("sub", "deeper");
		assertThat(PostChanges.between(current, OLD).changes())
			.containsExactly(new PostChanges.Change("### A1", Kind.CHANGED, "### A1\n\ndeeper"));
	}

	@Test
	void listsAddedSectionsInTheOrderOfTheCurrentContentAndRemovedOnesAfterThem() {
		String current = "# Title\n\n## B\n\nb body\n\n## New\n\nnew\n";
		PostChanges.Diff diff = PostChanges.between(current, OLD);
		assertThat(diff.structureChanged()).isTrue();
		assertThat(diff.changes()).containsExactly(new PostChanges.Change("## New", Kind.ADDED, "## New\n\nnew"),
				new PostChanges.Change("## A", Kind.REMOVED, null), new PostChanges.Change("### A1", Kind.REMOVED, null));
	}

	@Test
	void treatsARenamedHeadingAsRemovedAndAdded() {
		String current = OLD.replace("## B", "## Bee");
		PostChanges.Diff diff = PostChanges.between(current, OLD);
		assertThat(diff.structureChanged()).isTrue();
		assertThat(diff.changes()).containsExactly(new PostChanges.Change("## Bee", Kind.ADDED, "## Bee\n\nb body"),
				new PostChanges.Change("## B", Kind.REMOVED, null));
	}

	@Test
	void reportsAChangedOrderOfTheHeadingsAsStructureChangedWithoutAnyBodyChange() {
		String current = "# Title\n\n## B\n\nb body\n\n## A\n\na body\n\n### A1\n\nsub\n";
		PostChanges.Diff diff = PostChanges.between(current, OLD);
		assertThat(diff.structureChanged()).isTrue();
		assertThat(diff.changes()).isEmpty();
	}

	@Test
	void pairsDuplicateHeadingsInTheOrderTheyAppear() {
		String older = "## Note\n\nfirst\n\n## Note\n\nsecond\n";
		String current = "## Note\n\nfirst\n\n## Note\n\nchanged\n";
		assertThat(PostChanges.between(current, older).changes())
			.containsExactly(new PostChanges.Change("## Note", Kind.CHANGED, "## Note\n\nchanged"));
	}

}
