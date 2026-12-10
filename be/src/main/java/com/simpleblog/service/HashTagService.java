package com.simpleblog.service;

import java.util.List;

import com.simpleblog.component.HashTagTokens;
import com.simpleblog.component.HashTagWriter;
import com.simpleblog.dto.HashtagList;
import com.simpleblog.dto.HashtagRebuild;
import com.simpleblog.dto.PostHashTags;
import com.simpleblog.exception.InvalidHashtagLimitException;
import com.simpleblog.repository.HashTagRefRepository;
import com.simpleblog.repository.HashTagRepository;
import com.simpleblog.repository.OffsetPage;
import com.simpleblog.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The tag cloud of be/apispec.yaml and the rebuild of the tags from the posts. */
@Service
public class HashTagService {

	public static final int MIN_LIMIT = 1;

	public static final int MAX_LIMIT = 200;

	public static final int DEFAULT_LIMIT = 100;

	private final HashTagRepository tagRepository;

	private final HashTagRefRepository refRepository;

	private final PostRepository postRepository;

	private final HashTagWriter writer;

	private final HashTagTokens tokens;

	public HashTagService(HashTagRepository tagRepository, HashTagRefRepository refRepository, PostRepository postRepository,
			HashTagWriter writer, HashTagTokens tokens) {
		this.tagRepository = tagRepository;
		this.refRepository = refRepository;
		this.postRepository = postRepository;
		this.writer = writer;
		this.tokens = tokens;
	}

	/** The tags some post carries, the most used first; {@code limit} is the default one when the request has none. */
	@Transactional(readOnly = true)
	public HashtagList listOfHashtags(Integer limit) {
		int size = limit == null ? DEFAULT_LIMIT : limit;
		if (size < MIN_LIMIT || size > MAX_LIMIT) {
			throw new InvalidHashtagLimitException("limit must be from " + MIN_LIMIT + " to " + MAX_LIMIT);
		}
		return new HashtagList(this.tagRepository.listOfHashtags(new OffsetPage(0, size)));
	}

	/**
	 * Builds the rows of the tags again from the current hash tags of every post of type post, in one transaction: the rows are removed,
	 * the tags and the rows of the posts are made, and the counts are set to the number of rows. The history is not read.
	 */
	@Transactional
	public HashtagRebuild rebuild() {
		this.refRepository.deleteEvery();
		List<PostHashTags> posts = this.postRepository.listOfHashTags();
		posts.forEach((post) -> this.writer.attach(post.id(), this.tokens.tagsOf(post.hashTags())));
		this.tagRepository.recount();
		return new HashtagRebuild(posts.size(), (int) this.tagRepository.count());
	}

}
