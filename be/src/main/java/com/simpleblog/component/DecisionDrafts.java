package com.simpleblog.component;

import com.simpleblog.dto.DecisionInput;
import com.simpleblog.dto.DecisionReplacementInput;
import com.simpleblog.entity.DecisionDraft;
import com.simpleblog.entity.DecisionStatus;
import com.simpleblog.entity.Post;
import com.simpleblog.exception.InvalidDecisionException;

/**
 * Checks the text and the statuses of a decision request, so that the service only asks for the rules of the state. The context version
 * is the post's current version when a section is given; an agent's version is given and must not be above it.
 */
public final class DecisionDrafts {

	public static final int CONTENT_MAX = 4000;

	public static final int ANCHOR_MAX = 255;

	public static final int AGENT_MAX = 50;

	private DecisionDrafts() {
	}

	/** A person's decision or opinion on the screen: its status is DECIDED or OPINION; the rationale and the section are optional. */
	public static DecisionDraft person(DecisionInput input, Post post) {
		DecisionStatus status = statusOf(input.status(), DecisionStatus.DECIDED, DecisionStatus.OPINION);
		return new DecisionDraft(status, requiredText(input.content(), "content", CONTENT_MAX),
				optionalText(input.rationale(), "rationale", CONTENT_MAX), anchorOf(input.contextAnchor()), versionOf(input.contextAnchor(),
						post));
	}

	/** A person's replacement of a revoked decision: it is DECIDED, and its rationale and section are optional. */
	public static DecisionDraft replacement(DecisionReplacementInput input, Post post) {
		return new DecisionDraft(DecisionStatus.DECIDED, requiredText(input.content(), "content", CONTENT_MAX),
				optionalText(input.rationale(), "rationale", CONTENT_MAX), anchorOf(input.contextAnchor()),
				versionOf(input.contextAnchor(), post));
	}

	/** An agent's decision: its rationale and section are required, and the version it read is not above the post's. */
	public static DecisionDraft agent(String content, String rationale, String anchor, Long version, DecisionStatus status, Post post) {
		if (version == null || version < 0 || version > post.version()) {
			throw new InvalidDecisionException("contextVersion must be a version of the post that is not above its current one");
		}
		return new DecisionDraft(status, requiredText(content, "content", CONTENT_MAX), requiredText(rationale, "rationale", CONTENT_MAX),
				requiredText(anchor, "contextAnchor", ANCHOR_MAX), version);
	}

	/** An agent's opinion: its text is required, and it has no section. */
	public static DecisionDraft opinion(String content) {
		return new DecisionDraft(DecisionStatus.OPINION, requiredText(content, "content", CONTENT_MAX), null, null, null);
	}

	public static DecisionStatus statusOf(String code, DecisionStatus... allowed) {
		DecisionStatus status;
		try {
			status = DecisionStatus.of(code);
		}
		catch (IllegalArgumentException unknown) {
			throw new InvalidDecisionException("status is not a decision status: " + code);
		}
		for (DecisionStatus candidate : allowed) {
			if (candidate == status) {
				return status;
			}
		}
		throw new InvalidDecisionException("status " + code + " is not allowed here");
	}

	/** The position after which the events are read: a non-negative integer, or 0 when it is left out. */
	public static long cursorOf(String after) {
		if (after == null || after.isBlank()) {
			return 0;
		}
		try {
			long cursor = Long.parseLong(after);
			if (cursor < 0) {
				throw new InvalidDecisionException("after must not be negative");
			}
			return cursor;
		}
		catch (NumberFormatException notANumber) {
			throw new InvalidDecisionException("after must be an integer");
		}
	}

	public static String requiredText(String value, String field, int max) {
		if (value == null || value.isBlank()) {
			throw new InvalidDecisionException(field + " is required");
		}
		return limited(value, field, max);
	}

	public static String optionalText(String value, String field, int max) {
		return value == null || value.isBlank() ? null : limited(value, field, max);
	}

	private static String anchorOf(String anchor) {
		return optionalText(anchor, "contextAnchor", ANCHOR_MAX);
	}

	private static Long versionOf(String anchor, Post post) {
		return anchorOf(anchor) == null ? null : post.version();
	}

	private static String limited(String value, String field, int max) {
		if (value.length() > max) {
			throw new InvalidDecisionException(field + " is longer than " + max + " characters");
		}
		return value;
	}

}
