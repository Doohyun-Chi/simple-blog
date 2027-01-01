package com.simpleblog.component;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import com.simpleblog.dto.WorkRecordInput;
import com.simpleblog.dto.WorkRefInput;
import com.simpleblog.dto.WorkUsageInput;
import com.simpleblog.entity.WorklogEntryKind;
import com.simpleblog.entity.WorklogRefKind;
import com.simpleblog.exception.InvalidWorklogException;

/** The rules a recorded entry must keep, checked before anything is written. Pure: no database access. */
public final class WorklogRecordRules {

	/** How far an end may be ahead of the server's clock. */
	public static final long CLOCK_SKEW_SECONDS = 60;

	public static final int MAX_USAGE = 20;

	public static final int MAX_REFS = 50;

	public static final int MAX_SESSION = 100;

	public static final int MAX_VALUE = 500;

	private static final Pattern COMMIT = Pattern.compile("[0-9a-fA-F]{7,64}");

	private WorklogRecordRules() {
	}

	/** The interval must end after it starts, and not more than {@link #CLOCK_SKEW_SECONDS} after the server's {@code now}. */
	public static WorklogSpan spanOf(LocalDateTime start, LocalDateTime end, LocalDateTime now) {
		if (!end.isAfter(start)) {
			throw new InvalidWorklogException("endedDate must be after startedDate");
		}
		if (end.isAfter(now.plusSeconds(CLOCK_SKEW_SECONDS))) {
			throw new InvalidWorklogException("endedDate is more than 60 seconds ahead of the server's clock");
		}
		return new WorklogSpan(start, end);
	}

	/** An AGENT entry needs its session, its active time and its usage; a HUMAN entry takes none of them. */
	public static void checkKind(WorkRecordInput input, WorklogSpan span) {
		if (input.kind() == WorklogEntryKind.AGENT) {
			requireAgent(input);
		}
		else {
			requireHuman(input);
		}
		if (input.activeSeconds() != null && input.activeSeconds() > span.seconds()) {
			throw new InvalidWorklogException("activeSeconds is longer than the interval");
		}
	}

	private static void requireAgent(WorkRecordInput input) {
		if (input.sessionId() == null || input.activeSeconds() == null || input.usage() == null || input.usage().isEmpty()) {
			throw new InvalidWorklogException("an AGENT entry needs sessionId, activeSeconds and usage");
		}
		if (input.sessionId().isEmpty() || input.sessionId().length() > MAX_SESSION) {
			throw new InvalidWorklogException("sessionId must be 1 to 100 characters");
		}
		checkUsage(input.usage());
	}

	private static void requireHuman(WorkRecordInput input) {
		if (input.sessionId() != null || input.activeSeconds() != null || (input.usage() != null && !input.usage().isEmpty())) {
			throw new InvalidWorklogException("a HUMAN entry takes no sessionId, activeSeconds or usage");
		}
	}

	private static void checkUsage(List<WorkUsageInput> usage) {
		if (usage.size() > MAX_USAGE) {
			throw new InvalidWorklogException("usage has at most 20 models");
		}
		Set<String> models = new HashSet<>();
		for (WorkUsageInput row : usage) {
			if (!models.add(row.model())) {
				throw new InvalidWorklogException("a model is given twice in usage");
			}
		}
	}

	/** A commit is a hex hash of 7 to 64 characters, a pull request an https:// URL, and a decision names a decision of the post. */
	public static void checkRefs(List<WorkRefInput> refs) {
		if (refs != null && refs.size() > MAX_REFS) {
			throw new InvalidWorklogException("refs has at most 50 items");
		}
		if (refs != null) {
			refs.forEach(WorklogRecordRules::checkRef);
		}
	}

	private static void checkRef(WorkRefInput ref) {
		if (ref.kind() == WorklogRefKind.DECISION) {
			requireDecision(ref);
		}
		else {
			requireValue(ref);
		}
	}

	private static void requireDecision(WorkRefInput ref) {
		if (ref.decisionId() == null || ref.value() != null) {
			throw new InvalidWorklogException("a DECISION reference needs decisionId, and no value");
		}
	}

	private static void requireValue(WorkRefInput ref) {
		if (ref.decisionId() != null || ref.value() == null) {
			throw new InvalidWorklogException("a COMMIT or PR reference needs value, and no decisionId");
		}
		if (ref.value().isEmpty() || ref.value().length() > MAX_VALUE) {
			throw new InvalidWorklogException("value must be 1 to 500 characters");
		}
		if (ref.kind() == WorklogRefKind.COMMIT && !COMMIT.matcher(ref.value()).matches()) {
			throw new InvalidWorklogException("a COMMIT must be a hex hash of 7 to 64 characters");
		}
		if (ref.kind() == WorklogRefKind.PR && !isHttps(ref.value())) {
			throw new InvalidWorklogException("a PR must be an https:// URL");
		}
	}

	private static boolean isHttps(String value) {
		if (!value.startsWith("https://")) {
			return false;
		}
		try {
			return new URI(value).getHost() != null;
		}
		catch (java.net.URISyntaxException ex) {
			return false;
		}
	}

}
