package com.simpleblog.component;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.simpleblog.entity.IntegrationType;
import com.simpleblog.entity.PostIntegration;
import com.simpleblog.exception.InvalidPostException;
import com.simpleblog.repository.PostIntegrationRepository;
import org.springframework.stereotype.Component;

/**
 * The integrations connected to posts and templates (DBSCHEMA.md, "Post integration scheme"). A save keeps the rows that stay and
 * adds or removes only the difference, so a kept integration keeps its time. A post with no row is a plain post.
 */
@Component
public class PostIntegrations {

	private final PostIntegrationRepository repository;

	public PostIntegrations(PostIntegrationRepository repository) {
		this.repository = repository;
	}

	/** The integrations of the post or template; empty for a plain post. */
	public List<IntegrationType> listOf(long postId) {
		return this.repository.findByIdPostId(postId).stream().map(PostIntegration::type).toList();
	}

	/** The integrations of each of these posts by post id, read in one query; a post with none has no entry. */
	public Map<Long, List<IntegrationType>> mapOf(Collection<Long> postIds) {
		if (postIds.isEmpty()) {
			return Map.of();
		}
		return this.repository.findByIdPostIdIn(postIds).stream()
			.collect(Collectors.groupingBy(PostIntegration::postId, Collectors.mapping(PostIntegration::type, Collectors.toList())));
	}

	/**
	 * Makes the integrations of the post the wanted ones, in the save of the post. Null means no change; a repeated value counts once.
	 * A new integration gets a row at {@code now}, a removed one loses its row, and a kept one keeps its row and time.
	 */
	public void keep(long postId, List<IntegrationType> wanted, LocalDateTime now) {
		if (wanted == null) {
			return;
		}
		Set<IntegrationType> desired = EnumSet.noneOf(IntegrationType.class);
		desired.addAll(wanted);
		List<PostIntegration> stored = this.repository.findByIdPostId(postId);
		this.repository.deleteAll(stored.stream().filter((row) -> !desired.contains(row.type())).toList());
		Set<IntegrationType> kept = stored.stream().map(PostIntegration::type).collect(Collectors.toSet());
		this.repository.saveAll(desired.stream()
			.filter((type) -> !kept.contains(type))
			.map((type) -> PostIntegration.of(postId, type, now))
			.toList());
	}

	/** Connects the integrations of the source to the copy, as a copy of a post or template does; the source's records are not copied. */
	public void copy(long sourceId, long copyId, LocalDateTime now) {
		keep(copyId, listOf(sourceId), now);
	}

	/** Removes every integration of the post, when the post is deleted; the records made through them stay. */
	public void remove(long postId) {
		this.repository.deleteOfPost(postId);
	}

	/** A list that holds null is refused with 400; a list that is null means no change and is not checked. */
	public static void requireKnown(List<IntegrationType> integrations) {
		if (integrations != null && integrations.stream().anyMatch(Objects::isNull)) {
			throw new InvalidPostException("integrations must hold only ARCHITECTURE");
		}
	}

}
