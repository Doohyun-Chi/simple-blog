package com.simpleblog.component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.simpleblog.component.PostSections.Section;

/**
 * The sections that differ between the current content of a post and an older version of it, as be/mcpapispec.yaml defines
 * {@code PostChanges}. Sections are paired by their heading line: the n-th section of a name with the n-th of that name in the
 * older version (D-7). Each pair is compared by its own body, without its subsections.
 */
public final class PostChanges {

	private PostChanges() {
	}

	/** How a section differs: only the current content has it, both have it with another body, or only the older version has it. */
	public enum Kind {

		ADDED("added"),
		CHANGED("changed"),
		REMOVED("removed");

		private final String code;

		Kind(String code) {
			this.code = code;
		}

		public String code() {
			return this.code;
		}

	}

	/** One section that differs. {@code content} is its own body as it is now, and null for a removed section. */
	public record Change(String heading, Kind kind, String content) {
	}

	/** The differences: whether the headings, in their order, are not the same, and the sections that differ. */
	public record Diff(boolean structureChanged, List<Change> changes) {
	}

	public static Diff between(String current, String older) {
		PostSections now = new PostSections(current);
		PostSections then = new PostSections(older);
		Set<Section> paired = new HashSet<>();
		List<Change> changes = new ArrayList<>(changedOrAdded(now, then, paired));
		then.sections().stream().filter((section) -> !paired.contains(section))
		                        .forEach((section) -> changes.add(removed(section)));
		return new Diff(!now.listOfHeadings().equals(then.listOfHeadings()), changes);
	}

	/** The sections of the current content that are new or have another body, in their order; {@code paired} gets the older ones matched. */
	private static List<Change> changedOrAdded(PostSections now, PostSections then, Set<Section> paired) {
		Map<String, Deque<Section>> olds = byHeading(then.sections());
		List<Change> changes = new ArrayList<>();
		for (Section section : now.sections()) {
			String body = now.ownTextOf(section);
			Section old = take(olds, section.heading());
			if (old == null) {
				changes.add(new Change(section.heading(), Kind.ADDED, body));
				continue;
			}
			paired.add(old);
			if (!body.equals(then.ownTextOf(old))) {
				changes.add(new Change(section.heading(), Kind.CHANGED, body));
			}
		}
		return changes;
	}

	private static Change removed(Section section) {
		return new Change(section.heading(), Kind.REMOVED, null);
	}

	private static Map<String, Deque<Section>> byHeading(List<Section> sections) {
		Map<String, Deque<Section>> byName = new HashMap<>();
		sections.forEach((section) -> byName.computeIfAbsent(section.heading(), (name) -> new ArrayDeque<>()).add(section));
		return byName;
	}

	/** The next section of the older version with this name, or null when there is none left. */
	private static Section take(Map<String, Deque<Section>> byName, String heading) {
		Deque<Section> queue = byName.get(heading);
		return queue == null ? null : queue.poll();
	}

}
