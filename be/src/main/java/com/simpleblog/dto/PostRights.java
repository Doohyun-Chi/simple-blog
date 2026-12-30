package com.simpleblog.dto;

/**
 * What the requester may do with a post: change its body ({@code canEditBody}) and its title, slug, hashTags and status
 * ({@code canManage}). Whoever may manage the post may change the body too.
 */
public record PostRights(boolean canEditBody, boolean canManage) {

	public static final PostRights NONE = new PostRights(false, false);

	public static final PostRights MANAGER = new PostRights(true, true);

	/** The rights of two sources together: a right held through either one. */
	public PostRights union(PostRights other) {
		return new PostRights(this.canEditBody || other.canEditBody, this.canManage || other.canManage);
	}

}
