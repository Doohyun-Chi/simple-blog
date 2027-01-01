package com.simpleblog.service;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import com.simpleblog.component.DecisionAccess;
import com.simpleblog.component.DecisionDrafts;
import com.simpleblog.component.McpArguments;
import com.simpleblog.component.PostKeyArgument;
import com.simpleblog.dto.DecisionReplacementInput;
import com.simpleblog.entity.DecisionActor;
import com.simpleblog.entity.DecisionStatus;
import com.simpleblog.exception.DecisionConflictException;
import com.simpleblog.exception.DecisionNotFoundException;
import com.simpleblog.exception.InvalidDecisionException;
import com.simpleblog.exception.McpToolException;
import com.simpleblog.exception.PostNotFoundException;
import com.simpleblog.service.DecisionWriteService.StatusChange;
import com.simpleblog.service.DecisionWriteService.SyncInput;
import org.springframework.stereotype.Service;

import static com.simpleblog.component.DecisionRecordArgument.*;

/**
 * The nine tools of the architecture decisions (mcpapispec.yaml). They are kept apart from {@link McpPostTools}; {@link McpService} sends
 * a call to whichever of the two has the name. Every writing tool records the agent and its key's user; a refusal is one text, isError.
 */
@Service
public class McpDecisionTools {

	/** The text of every refusal for a post, issue or decision that the key's user may not see or change, or that does not exist. */
	static final String NO_DECISION = DecisionNotFoundException.MESSAGE;

	private final DecisionAccess access;

	private final DecisionQueryService query;

	private final DecisionWriteService write;

	private final UserService users;

	private final ObjectMapper mapper;

	private final Map<String, Function<McpArguments, Object>> tools;

	public McpDecisionTools(DecisionAccess access, DecisionQueryService query, DecisionWriteService write, UserService users,
			ObjectMapper mapper) {
		this.access = access;
		this.query = query;
		this.write = write;
		this.users = users;
		this.mapper = mapper;
		this.tools = toolsByName();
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
			return failureOf(NO_DECISION);
		}
		catch (InvalidDecisionException | DecisionConflictException | McpToolException ex) {
			return failureOf(ex.getMessage());
		}
	}

	private Map<String, Function<McpArguments, Object>> toolsByName() {
		return Map.ofEntries(
				Map.entry("create_decision_issue", this::createIssue),
				Map.entry("read_decision_issue", this::readIssue),
				Map.entry("list_decision_issues", this::listIssues),
				Map.entry("create_decision", this::createDecision),
				Map.entry("create_opinion", this::createOpinion),
				Map.entry("record_decision_answer", this::recordAnswer),
				Map.entry("apply_decision", this::applyDecision),
				Map.entry("list_decision_events", this::listEvents),
				Map.entry("sync_decision_issue", this::syncIssue));
	}

	private Object createIssue(McpArguments args) {
		long postId = this.access.postIdOfSlug(args.requiredText(PostKeyArgument.SLUG));
		return this.write.raise(postId, args.requiredText(QUESTION), agentOf(args));
	}

	private Object readIssue(McpArguments args) {
		long issueId = args.requiredLong(ISSUE_ID);
		return this.query.issueOf(this.access.postIdOfIssue(issueId), viewer(), issueId);
	}

	private Object listIssues(McpArguments args) {
		long postId = this.access.postIdOfSlug(args.requiredText(PostKeyArgument.SLUG));
		return this.query.summariesOf(postId, viewer(), DecisionFilter.of(args.optionalText(FILTER)));
	}

	private Object createDecision(McpArguments args) {
		String content = args.requiredText(CONTENT);
		String rationale = args.requiredText(RATIONALE);
		String anchor = args.requiredText(CONTEXT_ANCHOR);
		long version = args.requiredLong(CONTEXT_VERSION);
		DecisionStatus status = DecisionDrafts.statusOf(args.requiredText(STATUS), DecisionStatus.PENDING, DecisionStatus.DECIDED);
		long issueId = args.requiredLong(ISSUE_ID);
		return this.write.addDecision(this.access.postIdOfIssue(issueId), issueId,
				(post) -> DecisionDrafts.agent(content, rationale, anchor, version, status, post), agentOf(args));
	}

	private Object createOpinion(McpArguments args) {
		String content = args.requiredText(CONTENT);
		long issueId = args.requiredLong(ISSUE_ID);
		return this.write.addDecision(this.access.postIdOfIssue(issueId), issueId, (post) -> DecisionDrafts.opinion(content),
				agentOf(args));
	}

	private Object recordAnswer(McpArguments args) {
		long issueId = args.requiredLong(ISSUE_ID);
		long postId = this.access.postIdOfIssue(issueId);
		DecisionActor actor = consoleOf(args);
		Long decisionId = args.optionalLong(DECISION_ID);
		JsonNode replacement = args.optionalObject(REPLACEMENT);
		if (decisionId == null) {
			return firstDecision(args, postId, issueId, replacement, actor);
		}
		StatusChange change = StatusChange.of(args.requiredText(CURRENT_STATUS), args.requiredText(STATUS), replacementOf(replacement));
		return this.write.changeStatus(postId, issueId, decisionId, change, actor);
	}

	/** The person's first decision on an issue with no live one: its text is the replacement; currentStatus and status need a decisionId. */
	private Object firstDecision(McpArguments args, long postId, long issueId, JsonNode replacement, DecisionActor actor) {
		if (args.optionalText(CURRENT_STATUS) != null || args.optionalText(STATUS) != null) {
			throw new InvalidDecisionException("currentStatus and status go with decisionId");
		}
		if (replacement == null) {
			throw new InvalidDecisionException("replacement is required without decisionId");
		}
		DecisionReplacementInput input = replacementOf(replacement);
		return this.write.addDecision(postId, issueId, (post) -> DecisionDrafts.replacement(input, post), actor);
	}

	private Object applyDecision(McpArguments args) {
		long decisionId = args.requiredLong(DECISION_ID);
		return this.write.apply(this.access.postIdOfDecision(decisionId), decisionId, agentOf(args));
	}

	private Object listEvents(McpArguments args) {
		long postId = this.access.postIdOfSlug(args.requiredText(PostKeyArgument.SLUG));
		Long after = args.optionalLong(AFTER);
		return this.query.eventsOf(postId, viewer(), after == null ? 0 : after);
	}

	private Object syncIssue(McpArguments args) {
		long issueId = args.requiredLong(ISSUE_ID);
		SyncInput input = new SyncInput(args.optionalLong(DECISION_ID), args.optionalText(ANCHOR), args.optionalLong(VERSION));
		return this.write.sync(this.access.postIdOfIssue(issueId), issueId, input, agentOf(args));
	}

	/** The text of a replacement object: its content, rationale and section, each read as an argument of its own. */
	private static DecisionReplacementInput replacementOf(JsonNode replacement) {
		if (replacement == null) {
			return null;
		}
		McpArguments fields = new McpArguments(replacement);
		return new DecisionReplacementInput(fields.requiredText(CONTENT), fields.optionalText(RATIONALE),
				fields.optionalText(CONTEXT_ANCHOR));
	}

	private long viewer() {
		return this.users.currentViewerId();
	}

	private DecisionActor agentOf(McpArguments args) {
		return DecisionActor.agent(this.users.currentWriterId(), agentNameOf(args));
	}

	private DecisionActor consoleOf(McpArguments args) {
		return DecisionActor.console(this.users.currentWriterId(), agentNameOf(args));
	}

	private static String agentNameOf(McpArguments args) {
		return DecisionDrafts.requiredText(args.requiredText(AGENT_NAME), "agentName", DecisionDrafts.AGENT_MAX);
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
