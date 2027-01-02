package com.simpleblog.service;

import com.simpleblog.component.CommentArgument;
import com.simpleblog.component.DecisionLog;
import com.simpleblog.component.ChangeArgument;
import com.simpleblog.component.DecisionArgument;
import com.simpleblog.component.IntegrationArgument;
import com.simpleblog.component.ListArgument;
import com.simpleblog.component.PostFieldArgument;
import com.simpleblog.component.PostKeyArgument;
import com.simpleblog.component.SectionArgument;
import com.simpleblog.component.McpArguments;
import com.simpleblog.component.PostSections;
import com.simpleblog.component.SectionMode;
import com.simpleblog.dto.McpPostContent;
import com.simpleblog.dto.McpPostDecisions;
import com.simpleblog.dto.McpPostSection;
import com.simpleblog.dto.McpPostSectionStructure;
import com.simpleblog.dto.McpPostSummaries;
import com.simpleblog.dto.McpPostVersion;
import com.simpleblog.dto.McpPostWrite;
import com.simpleblog.dto.PostBody;
import com.simpleblog.dto.PostInput;
import com.simpleblog.dto.PostListRequest;
import com.simpleblog.entity.IntegrationType;
import com.simpleblog.entity.PostSource;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.entity.PostType;
import com.simpleblog.exception.CommentNotFoundException;
import com.simpleblog.exception.DuplicatePostSlugException;
import com.simpleblog.exception.InvalidCommentException;
import com.simpleblog.exception.InvalidPostException;
import com.simpleblog.exception.InvalidPostQueryException;
import com.simpleblog.exception.LinkedPostStatusException;
import com.simpleblog.exception.MediaNotFoundException;
import com.simpleblog.exception.McpException;
import com.simpleblog.exception.McpToolException;
import com.simpleblog.exception.NotPostAuthorException;
import com.simpleblog.exception.PostConflictException;
import com.simpleblog.exception.PostNotFoundException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * The tools of the MCP server over posts (be/mcpapispec.yaml): eight that read posts and templates, three that write drafts, and
 * one that reads the source of an image a post shows, such as a draw.io diagram. They run as the user of the current request,
 * which the MCP access key filter has put in place, so they go through {@link PostService} like the editor does and follow its
 * rules. A tool that cannot do what was asked answers a result with {@code isError}.
 */
@Service
public class McpPostTools {

	/** What a conflict answer adds to its text: how to see only the sections that changed (be/mcpapispec.yaml, C4). */
	private static final String READ_CHANGES = "To see only the sections that changed, call read_post_changes with "
			+ ChangeArgument.SINCE_VERSION.code() + " set to the " + PostKeyArgument.BASE_VERSION.code() + " you sent.";

	private final PostService postService;

	private final PostListService postListService;

	private final UserService userService;

	private final MediaService mediaService;

	private final TemplateService templateService;

	private final PostChangeService changeService;

	private final McpCommentTools commentTools;

	private final ObjectMapper mapper;

	private final Map<String, Function<McpArguments, Object>> tools;

	public McpPostTools(PostService postService,
			PostListService postListService,
			UserService userService,
			MediaService mediaService,
			TemplateService templateService,
			PostChangeService changeService,
			McpCommentTools commentTools,
			ObjectMapper mapper) {
		this.postService = postService;
		this.postListService = postListService;
		this.userService = userService;
		this.mediaService = mediaService;
		this.templateService = templateService;
		this.changeService = changeService;
		this.commentTools = commentTools;
		this.mapper = mapper;
		this.tools = toolsByName();
	}

	/** The result of the tool: its data, or the reason it failed. An unknown tool or malformed arguments are a {@link McpException}. */
	public ObjectNode call(String name, JsonNode arguments) {
		McpArguments args = new McpArguments(arguments);
		try {
			return resultOf(dataOf(name, args));
		}
		catch (PostConflictException ex) {
			return failureOf(conflictText(ex.getMessage()));
		}
		catch (PostNotFoundException | InvalidPostException | InvalidPostQueryException | DuplicatePostSlugException
				| NotPostAuthorException | McpToolException | MediaNotFoundException | LinkedPostStatusException
				| CommentNotFoundException | InvalidCommentException ex) {
			return failureOf(ex.getMessage());
		}
		catch (ObjectOptimisticLockingFailureException ex) {
			return failureOf(conflictText(staleText(ex)));
		}
	}

	/** The names of the tools that can be called. */
	public Set<String> toolNames() {
		return this.tools.keySet();
	}

	private Object dataOf(String name, McpArguments args) {
		Function<McpArguments, Object> tool = this.tools.get(name);
		if (tool == null) {
			throw McpException.invalidParams("Unknown tool: " + name);
		}
		return tool.apply(args);
	}

	/** What each tool of be/mcpapispec.yaml does with its arguments: the tools that read, and the tools that write. */
	private Map<String, Function<McpArguments, Object>> toolsByName() {
		return Stream.concat(readTools().entrySet().stream(), writeTools().entrySet().stream())
			.collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
	}

	/** The tools that read posts, their sections, changes and decisions, and the comments of a post. */
	private Map<String, Function<McpArguments, Object>> readTools() {
		return Map.ofEntries(
				Map.entry("list_posts", (McpArguments args) -> summaries(null, args)),
				Map.entry("search_posts", (McpArguments args) -> summaries(args.requiredText(ListArgument.QUERY), args)),
				Map.entry("list_templates", (McpArguments args) -> this.templateService.listOfTemplates()),
				Map.entry("read_post", (McpArguments args) -> contentOf(visible(args.requiredText(PostKeyArgument.SLUG)))),
				Map.entry("read_media_source", (McpArguments args) -> this.mediaService.sourceText(args.requiredText(PostKeyArgument.SLUG))),
				Map.entry("read_post_section_structure", (McpArguments args) -> structureOf(args.requiredText(PostKeyArgument.SLUG))),
				Map.entry("read_post_section",
						(McpArguments args) -> sectionOf(args.requiredText(PostKeyArgument.SLUG), args.requiredText(SectionArgument.HEADING))),
				Map.entry("read_post_changes",
						(McpArguments args) -> this.changeService.changesOf(args.requiredText(PostKeyArgument.SLUG), args.requiredLong(ChangeArgument.SINCE_VERSION))),
				Map.entry("read_post_decisions", this::decisionsOf),
				Map.entry("list_post_comments",
						(McpArguments args) -> this.commentTools.listComments(args.requiredText(PostKeyArgument.SLUG),
								args.optionalBoolean(CommentArgument.RESOLVED))));
	}

	/** The tools that write: a post created or updated, a section of a post updated, and a comment answered. */
	private Map<String, Function<McpArguments, Object>> writeTools() {
		return Map.ofEntries(
				Map.entry("create_post", (McpArguments args) -> McpPostWrite.from(create(args))),
				Map.entry("update_post", (McpArguments args) -> McpPostWrite.from(update(args))),
				Map.entry("update_post_section", this::updateSection),
				Map.entry("reply_post_comment",
						(McpArguments args) -> this.commentTools.reply(args.requiredText(PostKeyArgument.SLUG), args.requiredLong(CommentArgument.COMMENT_ID),
								args.requiredText(CommentArgument.COMMENT))));
	}

	private McpPostSummaries summaries(String query, McpArguments args) {
		long viewerId = this.userService.currentViewerId();
		return McpPostSummaries.from(this.postListService.listOfPosts(viewerId, PostListRequest.keyword(query, args.limit())));
	}

	/** The post with the simplified sources of the diagrams it shows, so a reader understands them without the images. */
	private McpPostContent contentOf(PostBody body) {
		return McpPostContent.from(body, this.mediaService.listOfDiagrams(body.content()));
	}

	/** The post when the user may see it: it is published, or the user wrote it. Otherwise it is as if it did not exist. */
	private PostBody visible(String slug) {
		return this.postService.postBody(slug);
	}

	/** A new post: always a draft, whatever else is asked. */
	private PostBody create(McpArguments args) {
		PostInput input = new PostInput(args.requiredText(PostFieldArgument.TITLE), args.requiredText(PostKeyArgument.SLUG),
				args.requiredText(PostFieldArgument.CONTENT), null,
				args.optionalText(PostFieldArgument.HASH_TAGS), null, null, null, integrationsOf(args));
		return this.postService.createPost(input, PostSource.MCP);
	}

	/** The integrations the tool connects to a new post, null when the argument is left out; an unknown code is invalid params. */
	private static List<IntegrationType> integrationsOf(McpArguments args) {
		List<String> codes = args.optionalTexts(IntegrationArgument.INTEGRATIONS);
		return codes == null ? null : codes.stream().map(McpPostTools::integrationOf).toList();
	}

	private static IntegrationType integrationOf(String code) {
		try {
			return IntegrationType.of(code);
		}
		catch (IllegalArgumentException unknown) {
			throw McpException.invalidParams("integrations has an unknown value: " + code);
		}
	}

	/** Changes the given fields of a draft post of the user; the status is left as it is. */
	private PostBody update(McpArguments args) {
		String slug = args.requiredText(PostKeyArgument.SLUG);
		long baseVersion = args.requiredLong(PostKeyArgument.BASE_VERSION);
		PostBody current = visible(slug);
		if (!current.canEdit()) {
			throw new McpToolException("Only the author can change the post: " + slug);
		}
		if (current.type() != PostType.POST || current.status() != PostStatus.DRAFT) {
			throw new McpToolException("Only a draft post can be changed: " + slug);
		}
		PostInput input = new PostInput(given(args.optionalText(PostFieldArgument.TITLE), current.title()),
				given(args.optionalText(PostKeyArgument.NEW_SLUG), slug),
				given(args.optionalText(PostFieldArgument.CONTENT), current.content()), null, args.optionalText(PostFieldArgument.HASH_TAGS), null,
				baseVersion, null, null);
		return this.postService.updatePost(slug, input, PostSource.MCP);
	}

	private McpPostSectionStructure structureOf(String slug) {
		PostBody body = visible(slug);
		return McpPostSectionStructure.of(body.slug(), body.version(), new PostSections(body.content()));
	}

	/** One section of the post with the simplified sources of the diagrams that section shows. */
	private McpPostSection sectionOf(String slug, String heading) {
		PostBody body = visible(slug);
		PostSections sections = new PostSections(body.content());
		String text = sections.textOf(sections.named(heading));
		return new McpPostSection(body.slug(), body.version(), heading, text, this.mediaService.listOfDiagrams(text));
	}

	/** The rows of the Decision Log asked for by {@code ids} or {@code fromId}, which exactly one of them must give. */
	private McpPostDecisions decisionsOf(McpArguments args) {
		List<Long> ids = args.optionalLongs(DecisionArgument.IDS);
		Long fromId = args.optionalLong(DecisionArgument.FROM_ID);
		if ((ids == null) == (fromId == null)) {
			throw McpException.invalidParams("Give exactly one of " + DecisionArgument.IDS.code() + " and " + DecisionArgument.FROM_ID.code());
		}
		PostBody body = visible(args.requiredText(PostKeyArgument.SLUG));
		return DecisionLog.answer(body.slug(), body.version(), body.content(), ids, fromId);
	}

	/** Changes one section of a draft of the user, by the rules of {@link #update}; only the version of the saved post is answered. */
	private McpPostVersion updateSection(McpArguments args) {
		String heading = args.requiredText(SectionArgument.HEADING);
		SectionMode mode = SectionMode.of(args.requiredText(SectionArgument.MODE));
		String content = args.requiredText(PostFieldArgument.CONTENT);
		String newHeading = args.optionalText(SectionArgument.NEW_HEADING);
		PostBody saved = this.postService.reviseContent(args.requiredText(PostKeyArgument.SLUG), args.requiredLong(PostKeyArgument.BASE_VERSION),
				(current) -> edited(current, heading, mode, content, newHeading), PostSource.MCP);
		return new McpPostVersion(saved.slug(), saved.version());
	}

	/** The content with the section changed, which leaves the headings outside the section as they are: they change with update_post. */
	private String edited(String current, String heading, SectionMode mode, String content, String newHeading) {
		PostSections sections = new PostSections(current);
		return sections.edited(sections.named(heading), mode, content, newHeading);
	}

	/** The answer of an update that lost a race with another save between its read and its write. */
	private String staleText(ObjectOptimisticLockingFailureException ex) {
		return new PostConflictException(this.postService.latestOf(ex.getIdentifier())).getMessage();
	}

	/** The answer of a save that carried an out of date version: the latest version, and how to see what changed since. */
	private String conflictText(String latest) {
		return latest + " " + READ_CHANGES;
	}

	private String given(String value, String current) {
		return value == null ? current : value;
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
