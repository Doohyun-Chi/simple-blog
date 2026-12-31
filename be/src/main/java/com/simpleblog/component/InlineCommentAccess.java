package com.simpleblog.component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.simpleblog.entity.CircleMember;
import com.simpleblog.entity.CirclePermission;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostInlineComment;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.exception.CircleForbiddenException;
import com.simpleblog.exception.PostNotFoundException;
import com.simpleblog.repository.CircleMemberRepository;
import com.simpleblog.repository.CirclePostRepository;
import com.simpleblog.repository.CircleRepository;
import com.simpleblog.repository.PostRepository;
import org.springframework.stereotype.Component;

/**
 * Decides who may read and write the inline comments of a circle post: a member with COMMENT in a circle the post is linked to. A post
 * with no link, or a requester who is a member of none of its circles, is 404; a member without COMMENT is 403.
 */
@Component
public class InlineCommentAccess {

	private final PostRepository postRepository;

	private final SlugEncoder slugEncoder;

	private final CirclePostRepository linkRepository;

	private final CircleMemberRepository memberRepository;

	private final CircleRepository circleRepository;

	public InlineCommentAccess(PostRepository postRepository, SlugEncoder slugEncoder, CirclePostRepository linkRepository,
			CircleMemberRepository memberRepository, CircleRepository circleRepository) {
		this.postRepository = postRepository;
		this.slugEncoder = slugEncoder;
		this.linkRepository = linkRepository;
		this.memberRepository = memberRepository;
		this.circleRepository = circleRepository;
	}

	/** The post with this slug, for a read of its comments. */
	public Post readable(String slug, long viewerId) {
		Post post = foundOf(slug);
		requireCommentIn(post, slug, viewerId);
		return post;
	}

	/**
	 * The time after which the comments of the post are shown: the earliest time it was listed in a circle. A comment made at or before it
	 * is treated as not there; null when the post is listed nowhere.
	 */
	public LocalDateTime shownSince(Post post) {
		return this.linkRepository.listedSinceOf(post.id()).orElse(null);
	}

	/** Whether a comment is shown: made after {@code since}, the time the post was listed; a comment made at or before it is not there. */
	public static boolean isShown(PostInlineComment comment, LocalDateTime since) {
		return since != null && comment.createdAt().isAfter(since);
	}

	/** The post, already read: the same rights as {@link #readable(String, long)}. */
	public Post readable(Post post, long viewerId) {
		requireCommentIn(post, post.slug(), viewerId);
		return post;
	}

	/**
	 * The post with this slug, for a write: the linked circles are locked first, in ascending id order as PostAccess does, then the post
	 * row, and only then are the rights read.
	 */
	public Post lockedForWrite(String slug, long viewerId) {
		Post listed = foundOf(slug);
		this.linkRepository.listOfCircleIdsOf(listed.id()).stream().sorted().forEach(this.circleRepository::lockedById);
		Post post = this.postRepository.lockedById(listed.id()).orElseThrow(() -> new PostNotFoundException(slug));
		requireCommentIn(post, slug, viewerId);
		return post;
	}

	private Post foundOf(String slug) {
		return this.postRepository.post(this.slugEncoder.encode(slug)).orElseThrow(() -> new PostNotFoundException(slug));
	}

	private void requireCommentIn(Post post, String slug, long viewerId) {
		if (post.status() == PostStatus.DRAFT && !post.editableBy(viewerId)) {
			throw new PostNotFoundException(slug);
		}
		boolean member = false;
		for (Long circleId : this.linkRepository.listOfCircleIdsOf(post.id())) {
			Optional<CircleMember> found = this.memberRepository.findByCircleIdAndUserId(circleId, viewerId);
			if (found.isPresent() && found.get().can(CirclePermission.COMMENT)) {
				return;
			}
			member |= found.isPresent();
		}
		if (member) {
			throw new CircleForbiddenException("The requester is a member without COMMENT in a circle of this post.");
		}
		throw new PostNotFoundException(slug);
	}

}
