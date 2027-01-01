package com.simpleblog.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import com.simpleblog.component.DecisionAccess;
import com.simpleblog.component.DecisionRecordArgument;
import com.simpleblog.component.McpArguments;
import com.simpleblog.component.PostKeyArgument;
import com.simpleblog.component.WorklogArgument;
import com.simpleblog.component.WorklogTimes;
import com.simpleblog.dto.GapReasonInput;
import com.simpleblog.dto.WorkRecordInput;
import com.simpleblog.dto.WorkRefInput;
import com.simpleblog.dto.WorkUsageInput;
import com.simpleblog.entity.DecisionActor;
import com.simpleblog.entity.StallReason;
import com.simpleblog.entity.WorklogEntryKind;
import com.simpleblog.entity.WorklogRefKind;
import com.simpleblog.entity.WorklogStage;
import com.simpleblog.exception.DecisionNotFoundException;
import com.simpleblog.exception.InvalidDecisionException;
import com.simpleblog.exception.InvalidWorklogException;
import com.simpleblog.exception.McpToolException;
import com.simpleblog.exception.PostNotFoundException;
import com.simpleblog.exception.WorklogCompletedException;
import org.springframework.stereotype.Service;

/**
 * The four worklog tools of mcpapispec.yaml. Their rights and their refusal texts are those of the decision tools; a worklog is answered
 * as a person or an agent of the key sees it, and a refused call changes nothing.
 */
@Service
public class McpWorklogTools {

	private final DecisionAccess access;

	private final WorklogWriteService write;

	private final WorklogQueryService query;

	private final UserService users;

	private final ObjectMapper mapper;

	private final Map<String, Function<McpArguments, Object>> tools;

	public McpWorklogTools(DecisionAccess access, WorklogWriteService write, WorklogQueryService query, UserService users,
			ObjectMapper mapper) {
		this.access = access;
		this.write = write;
		this.query = query;
		this.users = users;
		this.mapper = mapper;
		this.tools = Map.of(
				"open_worklog", this::open,
				"record_work", this::record,
				"read_worklog", this::read,
				"complete_worklog", this::complete);
	}

	/** The names of the tools of this class. */
	public Set<String> toolNames() {
		return this.tools.keySet();
	}

	public boolean handles(String name) {
		return this.tools.containsKey(name);
	}

	/** The result of the tool: its data, or the reason it was refused. */
	public ObjectNode call(String name, JsonNode arguments) {
		McpArguments args = new McpArguments(arguments);
		try {
			return resultOf(this.tools.get(name).apply(args));
		}
		catch (DecisionNotFoundException | PostNotFoundException ex) {
			return failureOf(DecisionNotFoundException.MESSAGE);
		}
		catch (InvalidWorklogException | InvalidDecisionException | WorklogCompletedException | McpToolException ex) {
			return failureOf(ex.getMessage());
		}
	}

	private Object open(McpArguments args) {
		long postId = this.access.postIdOfSlug(args.requiredText(PostKeyArgument.SLUG));
		return this.write.open(postId, args.requiredText(WorklogArgument.TITLE), DecisionActor.agent(this.users.currentWriterId(), null));
	}

	private Object record(McpArguments args) {
		long worklogId = args.requiredLong(WorklogArgument.WORKLOG_ID);
		long postId = this.access.postIdOfWorklog(worklogId);
		DecisionActor actor = DecisionActor.agent(this.users.currentWriterId(), args.requiredText(DecisionRecordArgument.AGENT_NAME));
		return this.write.recordWork(postId, worklogId, inputOf(args), actor);
	}

	private Object read(McpArguments args) {
		long worklogId = args.requiredLong(WorklogArgument.WORKLOG_ID);
		return this.query.readOf(this.access.postIdOfWorklog(worklogId), this.users.currentViewerId(), worklogId);
	}

	private Object complete(McpArguments args) {
		long worklogId = args.requiredLong(WorklogArgument.WORKLOG_ID);
		long postId = this.access.postIdOfWorklog(worklogId);
		DecisionActor actor = DecisionActor.console(this.users.currentWriterId(), null);
		return this.write.complete(postId, worklogId, actor, reasonsOf(args.optionalArray(WorklogArgument.GAP_REASONS)));
	}

	private static WorkRecordInput inputOf(McpArguments args) {
		WorklogEntryKind kind = kindOf(args.requiredText(WorklogArgument.KIND));
		return new WorkRecordInput(kind, enumOf(WorklogStage.class, args.requiredText(WorklogArgument.STAGE), "stage"),
				args.requiredText(WorklogArgument.SUMMARY), args.requiredText(DecisionRecordArgument.AGENT_NAME),
				timeOf(args.requiredText(WorklogArgument.STARTED_DATE), "startedDate"),
				timeOf(args.requiredText(WorklogArgument.ENDED_DATE), "endedDate"),
				args.optionalText(WorklogArgument.SESSION_ID), args.optionalLong(WorklogArgument.ACTIVE_SECONDS),
				usageOf(args.optionalArray(WorklogArgument.USAGE)), refsOf(args.optionalArray(WorklogArgument.REFS)));
	}

	private static WorklogEntryKind kindOf(String text) {
		WorklogEntryKind kind = enumOf(WorklogEntryKind.class, text, "kind");
		if (kind == WorklogEntryKind.STALLED) {
			throw new InvalidWorklogException("kind must be AGENT or HUMAN");
		}
		return kind;
	}

	private static List<WorkUsageInput> usageOf(JsonNode rows) {
		if (rows == null) {
			return null;
		}
		return rows.valueStream().map((row) -> {
			McpArguments fields = new McpArguments(row);
			return new WorkUsageInput(fields.requiredText(WorklogArgument.MODEL), fields.requiredLong(WorklogArgument.CALL_COUNT),
					fields.requiredLong(WorklogArgument.OUTPUT_TOKENS), fields.requiredLong(WorklogArgument.CACHE_READ_TOKENS),
					fields.requiredLong(WorklogArgument.CACHE_WRITE_TOKENS), fields.requiredLong(WorklogArgument.UNCACHED_INPUT_TOKENS));
		}).toList();
	}

	private static List<WorkRefInput> refsOf(JsonNode rows) {
		if (rows == null) {
			return null;
		}
		return rows.valueStream().map((row) -> {
			McpArguments fields = new McpArguments(row);
			WorklogRefKind kind = enumOf(WorklogRefKind.class, fields.requiredText(WorklogArgument.KIND), "kind");
			return new WorkRefInput(kind, fields.optionalText(WorklogArgument.VALUE), fields.optionalLong(DecisionRecordArgument.DECISION_ID));
		}).toList();
	}

	private static List<GapReasonInput> reasonsOf(JsonNode rows) {
		if (rows == null) {
			return List.of();
		}
		return rows.valueStream().map((row) -> {
			McpArguments fields = new McpArguments(row);
			return new GapReasonInput(gapTimeOf(fields.requiredText(WorklogArgument.STARTED_DATE), "startedDate"),
					gapTimeOf(fields.requiredText(WorklogArgument.ENDED_DATE), "endedDate"),
					enumOf(StallReason.class, fields.requiredText(WorklogArgument.REASON), "reason"));
		}).toList();
	}

	/** A gap's time as a worklog answers it, which has no offset; one with an offset is read too. */
	private static LocalDateTime gapTimeOf(String text, String field) {
		try {
			return WorklogTimes.kstOrLocal(text);
		}
		catch (DateTimeParseException ex) {
			throw new InvalidWorklogException(field + " must be a date-time");
		}
	}

	private static LocalDateTime timeOf(String text, String field) {
		try {
			return WorklogTimes.kstOf(text);
		}
		catch (DateTimeParseException ex) {
			throw new InvalidWorklogException(field + " must be an RFC 3339 date-time");
		}
	}

	private static <E extends Enum<E>> E enumOf(Class<E> type, String text, String field) {
		try {
			return Enum.valueOf(type, text);
		}
		catch (IllegalArgumentException ex) {
			throw new InvalidWorklogException(field + " is not a known value");
		}
	}

	private ObjectNode resultOf(Object data) {
		JsonNode node = this.mapper.valueToTree(data);
		ObjectNode result = textResult(node.toString(), false);
		result.set("structuredContent", node);
		return result;
	}

	private ObjectNode failureOf(String reason) {
		return textResult(reason, true);
	}

	private ObjectNode textResult(String text, boolean isError) {
		ObjectNode result = this.mapper.createObjectNode();
		result.put("isError", isError);
		result.putArray("content").addObject().put("type", "text").put("text", text);
		return result;
	}

}
