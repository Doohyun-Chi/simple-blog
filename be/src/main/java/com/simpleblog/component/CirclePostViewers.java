package com.simpleblog.component;

import java.util.List;

import com.simpleblog.entity.CircleMember;
import com.simpleblog.entity.CirclePermission;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.repository.CircleMemberRepository;
import com.simpleblog.repository.CirclePostRepository;
import org.springframework.stereotype.Component;

/**
 * Decides whether a private post listed in circles may be read by a user: a member with VIEW of one of the circles it is listed in.
 * The memberships are read on every call and never cached, as the circle access is.
 */
@Component
public class CirclePostViewers {

	private final CirclePostRepository linkRepository;

	private final CircleMemberRepository memberRepository;

	public CirclePostViewers(CirclePostRepository linkRepository, CircleMemberRepository memberRepository) {
		this.linkRepository = linkRepository;
		this.memberRepository = memberRepository;
	}

	/** Whether the post is listed in at least one circle. */
	public boolean isListed(long postId) {
		return this.linkRepository.countByPostId(postId) > 0;
	}

	/** Whether the post is listed in more than one circle. */
	public boolean isListedInSeveral(long postId) {
		return this.linkRepository.countByPostId(postId) > 1;
	}

	/** Whether the user may read the post at all: a published post, the author's own, or a private one a circle it is listed in shows to the user. */
	public boolean readableBy(Post post, long userId) {
		return post.status() == PostStatus.PUBLISH || post.editableBy(userId)
			|| (post.status() == PostStatus.PRIVATE && canRead(post.id(), userId));
	}

	/** Whether the user holds VIEW in a circle the post is listed in. An anonymous visitor, or a post in no circle, is never one. */
	public boolean canRead(long postId, long userId) {
		List<Long> circleIds = this.linkRepository.listOfCircleIdsOf(postId);
		if (circleIds.isEmpty()) {
			return false;
		}
		return this.memberRepository.findAllByUserId(userId).stream()
			.filter((member) -> circleIds.contains(member.circleId()))
			.anyMatch((member) -> member.can(CirclePermission.VIEW));
	}

}
