package com.simpleblog.component;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.simpleblog.dto.PostBody;
import com.simpleblog.dto.PostConflict;
import com.simpleblog.dto.PostInput;
import com.simpleblog.dto.PostRights;
import com.simpleblog.dto.SoleCircle;
import com.simpleblog.exception.CircleForbiddenException;
import com.simpleblog.entity.CircleMember;
import com.simpleblog.entity.CirclePermission;
import com.simpleblog.entity.CirclePost;
import com.simpleblog.entity.IntegrationType;
import com.simpleblog.entity.Post;
import com.simpleblog.entity.PostStatus;
import com.simpleblog.exception.NotEditableFieldException;
import com.simpleblog.exception.NotPostAuthorException;
import com.simpleblog.exception.PostConflictException;
import com.simpleblog.exception.PostNotFoundException;
import com.simpleblog.repository.CircleMemberRepository;
import com.simpleblog.repository.CircleRepository;
import com.simpleblog.repository.CirclePostRepository;
import com.simpleblog.repository.PostRepository;
import com.simpleblog.service.UserService;

/**
 * Decides what the requester may do with a post (be/apispec.yaml, updatePost): the author, or the Captain of a circle the post is
 * linked to, may change the title, slug, hashTags and status; a member whose link allows co-editing and who holds EDIT may change
 * the body. A changed value without that right is refused with 403; the version is compared after that.
 */
@Component
public class PostAccess {

	private final PostRepository postRepository;

	private final SlugEncoder slugEncoder;

	private final UserService userService;

	private final CirclePostRepository linkRepository;

	private final CircleMemberRepository memberRepository;

	private final CircleRepository circleRepository;

	private final PostIntegrations integrations;

	public PostAccess(PostRepository postRepository, SlugEncoder slugEncoder, UserService userService,
			CirclePostRepository linkRepository, CircleMemberRepository memberRepository, CircleRepository circleRepository,
			PostIntegrations integrations) {
		this.postRepository = postRepository;
		this.slugEncoder = slugEncoder;
		this.userService = userService;
		this.linkRepository = linkRepository;
		this.memberRepository = memberRepository;
		this.circleRepository = circleRepository;
		this.integrations = integrations;
	}

	/** The post with this slug when the requester may change its body and the version is the current one: a body-only change. */
	public Post bodyEditable(String slug, long version) {
		Post post = visibleOf(slug, this.userService.currentViewerId());
		lockLinkedCircles(post);
		requireBodyRight(post, rightsOf(post, this.userService.currentViewerId()), slug);
		requireVersion(post, version);
		return post;
	}

	/** The post with this slug for an update of its fields: body right, the fields the requester may change, then the version. */
	public Post updatable(String slug, PostInput input) {
		Post post = visibleOf(slug, this.userService.currentViewerId());
		lockLinkedCircles(post);
		long viewerId = this.userService.currentViewerId();
		PostRights rights = rightsOf(post, viewerId);
		requireBodyRight(post, rights, slug);
		requireChangedFieldsAllowed(post, input, rights);
		requireAuthorForIntegrations(post, input, viewerId);
		requireAuthorForStatus(post, input, viewerId);
		requirePublishForPrivate(post, input, viewerId);
		requireVersion(post, input.version());
		return post;
	}

	/** The body of the post as the requester sees it: the rights of the requester, and their bookmark of it. */
	public PostBody bodyOf(Post post, long viewerId, Long bookmarkId) {
		PostRights rights = rightsOf(post, viewerId);
		List<IntegrationType> connected = rights.canEditBody() ? this.integrations.listOf(post.id()) : null;
		return PostBody.from(post, viewerId, rights, soleCircleOf(post), bookmarkId, connected);
	}

	/** The circle of the post's link when it is linked to exactly one circle; null for none or for several. */
	private SoleCircle soleCircleOf(Post post) {
		List<CirclePost> links = this.linkRepository.findByPostId(post.id());
		if (links.size() != 1) {
			return null;
		}
		CirclePost link = links.get(0);
		return this.circleRepository.findById(link.circleId())
			.map((circle) -> new SoleCircle(circle.slug(), link.allowCoedit()))
			.orElse(null);
	}

	/** The requester's rights over the post: the author's, else those held through the circles the post is linked to. */
	public PostRights rightsOf(Post post, long viewerId) {
		if (viewerId == UserService.ANONYMOUS) {
			return PostRights.NONE;
		}
		if (post.editableBy(viewerId)) {
			return PostRights.MANAGER;
		}
		if (post.status() == PostStatus.DRAFT) {
			return PostRights.NONE;
		}
		return this.linkRepository.findByPostId(post.id())
			.stream()
			.map((link) -> rightsInCircle(link, viewerId))
			.reduce(PostRights.NONE, PostRights::union);
	}

	private PostRights rightsInCircle(CirclePost link, long viewerId) {
		return this.memberRepository.findByCircleIdAndUserId(link.circleId(), viewerId)
			.map((member) -> rightsOfMember(member, link))
			.orElse(PostRights.NONE);
	}

	/** A Captain manages the post; a member who holds EDIT may change the body when the link allows co-editing. */
	private static PostRights rightsOfMember(CircleMember member, CirclePost link) {
		if (member.isCaptain()) {
			return PostRights.MANAGER;
		}
		return new PostRights(link.allowCoedit() && member.can(CirclePermission.EDIT), false);
	}

	/** Locks the circles the post is linked to, in ascending id order, before any right is read: the project's lock order. */
	private void lockLinkedCircles(Post post) {
		lockCirclesOf(post.id());
	}

	private void lockCirclesOf(long postId) {
		this.linkRepository.listOfCircleIdsOf(postId).stream()
			.sorted()
			.forEach(this.circleRepository::lockedById);
	}

	/**
	 * The id of the post with this slug, read as a plain id: an entity read before the locks would keep the state it had then, and a
	 * decision write reads its state again only after it holds the locks.
	 */
	public long idOfSlug(String slug) {
		return this.postRepository.idOfSlug(this.slugEncoder.encode(slug)).orElseThrow(() -> new PostNotFoundException(slug));
	}

	/**
	 * Locks the circles of the post with this id in ascending order, then the post row, and returns the post as it is after the locks.
	 * Every writer of a post takes the locks in this order, so a decision write waits for a post save and the other way round.
	 */
	public Post lockedPostOfId(long postId) {
		lockCirclesOf(postId);
		return this.postRepository.lockedById(postId).orElseThrow(() -> new PostNotFoundException(String.valueOf(postId)));
	}

	/** The post with this id as the requester may see it, with the same rule as {@link #visibleOf}: a draft is its author's only. */
	public Post visibleOfId(long postId, long viewerId) {
		Post post = this.postRepository.findById(postId).orElseThrow(() -> new PostNotFoundException(String.valueOf(postId)));
		if (post.status() == PostStatus.DRAFT && !post.editableBy(viewerId)) {
			throw new PostNotFoundException(String.valueOf(postId));
		}
		return post;
	}

	/** The post with this slug as the requester may see it: a draft of a circle is its author's only, to anyone else it is not found. */
	private Post visibleOf(String slug, long viewerId) {
		Post post = foundOf(slug);
		if (post.status() == PostStatus.DRAFT && !post.editableBy(viewerId)) {
			throw new PostNotFoundException(slug);
		}
		return post;
	}

	private Post foundOf(String slug) {
		return this.postRepository.post(this.slugEncoder.encode(slug)).orElseThrow(() -> new PostNotFoundException(slug));
	}

	private static void requireBodyRight(Post post, PostRights rights, String slug) {
		if (!rights.canEditBody()) {
			throw new NotPostAuthorException(slug);
		}
	}

	/** Refuses a change of a field the requester may not change; a value equal to the stored one, or a missing one, is no change. */
	private void requireChangedFieldsAllowed(Post post, PostInput input, PostRights rights) {
		if (!rights.canManage() && changesManagedField(post, input)) {
			throw new NotEditableFieldException(post.slug());
		}
	}

	/**
	 * The integrations are the author's alone, whatever the other rights: a Captain and a co-editor may not change them. A list equal
	 * to the stored one, in any order, is no change; null is no change too.
	 */
	private void requireAuthorForIntegrations(Post post, PostInput input, long viewerId) {
		if (input.integrations() == null || post.editableBy(viewerId)) {
			return;
		}
		if (!Set.copyOf(input.integrations()).equals(Set.copyOf(this.integrations.listOf(post.id())))) {
			throw new NotPostAuthorException(post.slug());
		}
	}

	/** The status of a circle post is its author's alone: a Captain may change its fields, not its status (architecture-for-circle #140). */
	private static void requireAuthorForStatus(Post post, PostInput input, long viewerId) {
		if (input.status() != null && input.status() != post.status() && !post.editableBy(viewerId)) {
			throw new NotPostAuthorException(post.slug());
		}
	}

	/** Moving a post to private needs PUBLISH in every circle it is linked to; an author who has left one has none, so is refused (403). */
	private void requirePublishForPrivate(Post post, PostInput input, long viewerId) {
		if (input.status() != PostStatus.PRIVATE || post.status() == PostStatus.PRIVATE) {
			return;
		}
		for (Long circleId : this.linkRepository.listOfCircleIdsOf(post.id())) {
			boolean may = this.memberRepository.findByCircleIdAndUserId(circleId, viewerId)
				.filter((member) -> member.can(CirclePermission.PUBLISH))
				.isPresent();
			if (!may) {
				throw new CircleForbiddenException("Publishing the post to its circles needs PUBLISH in each of them");
			}
		}
	}

	private boolean changesManagedField(Post post, PostInput input) {
		return differs(input.title(), post.title())
			|| (input.slug() != null && differs(this.slugEncoder.encode(input.slug()), post.slug()))
			|| differs(input.hashTags(), Objects.requireNonNullElse(post.hashTags(), ""))
			|| (input.status() != null && input.status() != post.status());
	}

	private static boolean differs(String value, String stored) {
		return value != null && !value.equals(stored);
	}

	/** A save with another version is a conflict; the answer carries the latest post with its integrations. */
	private void requireVersion(Post post, Long version) {
		if (!post.version().equals(version)) {
			throw new PostConflictException(PostConflict.from(post, this.integrations.listOf(post.id())));
		}
	}

}
