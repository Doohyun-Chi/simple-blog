package com.simpleblog.component;

import java.util.Collection;
import java.util.Map;

import com.simpleblog.repository.HashTagRefRepository;
import com.simpleblog.repository.HashTagRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Puts a post's tags in and takes them out of TB_HASHTAG_REF. The count of a tag follows the rows: it is raised only when the
 * row was really added and lowered only when the row was really removed, so an event that comes twice, or the migration, counts
 * nothing twice.
 */
@Component
public class HashTagWriter {

	private final HashTagRepository tagRepository;

	private final HashTagRefRepository refRepository;

	private final HashTagCreator creator;

	public HashTagWriter(HashTagRepository tagRepository, HashTagRefRepository refRepository, HashTagCreator creator) {
		this.tagRepository = tagRepository;
		this.refRepository = refRepository;
		this.creator = creator;
	}

	/** Adds the post to each of these tags, by key and word, making the tags that are missing. */
	@Transactional
	public void attach(long postId, Map<String, String> tags) {
		tags.forEach((key, word) -> {
			long tagId = this.creator.idOf(key, word);
			if (this.refRepository.insertIfAbsent(tagId, postId) == 1) {
				this.tagRepository.increase(tagId);
			}
		});
	}

	/** Takes the post off the tags with these keys and puts it on the tags that are added, as one change. */
	@Transactional
	public void change(long postId, Map<String, String> added, Collection<String> removedKeys) {
		attach(postId, added);
		removedKeys.forEach((key) -> this.tagRepository.findByTagKey(key).ifPresent((tag) -> detachFrom(tag.id(), postId)));
	}

	/** Removes the post from every tag the rows say it has: the way out when the post is deleted and its history is gone. */
	@Transactional
	public void detachAll(long postId) {
		this.refRepository.listOfTagIds(postId).forEach((tagId) -> detachFrom(tagId, postId));
	}

	private void detachFrom(long tagId, long postId) {
		if (this.refRepository.deleteOf(tagId, postId) == 1) {
			this.tagRepository.decrease(tagId);
		}
	}

}
