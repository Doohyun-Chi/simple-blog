package com.simpleblog.service;

import java.util.List;
import java.util.Objects;

import com.simpleblog.component.ChangeArgument;
import com.simpleblog.component.PostChanges;
import com.simpleblog.dto.McpPostChanges;
import com.simpleblog.dto.McpPostChanges.Change;
import com.simpleblog.dto.PostBody;
import com.simpleblog.dto.PostHistory;
import com.simpleblog.dto.PostHistoryVersion;
import com.simpleblog.exception.McpToolException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The sections of a post that changed since a version the client read, for {@code read_post_changes} of be/mcpapispec.yaml. The
 * current content is compared with the highest saved version at or below that version, which the history of the post shows to
 * its requester (see {@link PostHistoryService}).
 */
@Service
public class PostChangeService {

	private final PostService postService;

	private final PostHistoryService historyService;

	private final MediaService mediaService;

	public PostChangeService(PostService postService, PostHistoryService historyService, MediaService mediaService) {
		this.postService = postService;
		this.historyService = historyService;
		this.mediaService = mediaService;
	}

	@Transactional(readOnly = true)
	public McpPostChanges changesOf(String slug, long sinceVersion) {
		PostBody body = this.postService.postBody(slug);
		if (sinceVersion > body.version()) {
			throw new McpToolException(ChangeArgument.SINCE_VERSION.code() + " " + sinceVersion
					+ " is above the version of the post, " + body.version() + ".");
		}
		if (sinceVersion == body.version()) {
			return new McpPostChanges(body.slug(), body.version(), sinceVersion, null, false, List.of());
		}
		PostHistoryVersion older = atOrBelow(slug, sinceVersion);
		PostChanges.Diff diff = PostChanges.between(body.content(), older.content());
		String title = Objects.equals(body.title(), older.title()) ? null : body.title();
		return new McpPostChanges(body.slug(), body.version(), older.version(), title, diff.structureChanged(), mcpChangesOf(diff));
	}

	/** The saved version with the highest number at or below {@code sinceVersion} that the requester may read. */
	private PostHistoryVersion atOrBelow(String slug, long sinceVersion) {
		PostHistory history = this.historyService.history(slug);
		String missing = "The post has no history at or before version " + sinceVersion
				+ ". Read it with read_post_section_structure and read_post_section.";
		return history.versions().stream().filter((entry) -> entry.version() <= sinceVersion)
		                                  .findFirst()
		                                  .map((entry) -> this.historyService.historyVersion(slug, entry.version()))
		                                  .orElseThrow(() -> new McpToolException(missing));
	}

	private List<Change> mcpChangesOf(PostChanges.Diff diff) {
		return diff.changes().stream()
		                              .map(this::changeOf)
		                              .toList();
	}

	private Change changeOf(PostChanges.Change change) {
		if (change.content() == null) {
			return new Change(change.heading(), change.kind().code(), null, null);
		}
		return new Change(change.heading(), change.kind().code(), change.content(), this.mediaService.listOfDiagrams(change.content()));
	}

}
