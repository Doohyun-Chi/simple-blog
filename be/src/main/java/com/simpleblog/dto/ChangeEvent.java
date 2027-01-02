package com.simpleblog.dto;

/**
 * A change that can alert users (architecture-for-notification). It is published in the transaction of the change and processed
 * after the commit, by the processor of its kind: post, comment, decision or circle. Nothing here holds a content of a post or a
 * comment; the processor reads what it needs when it runs.
 */
public sealed interface ChangeEvent {

	/** Who made the change; every kind carries its actor, so the alert can name them. */
	ChangeActor actor();

	/** The content (title or body) of a post changed; the body changes are merged every few minutes. */
	record PostBodyChanged(long postId, ChangeActor actor) implements ChangeEvent {
	}

	/** A root comment ({@code parentId} null) or a reply to one, which the processor looks up. */
	record CommentPosted(long postId, long commentId, ChangeActor actor) implements ChangeEvent {
	}

	/** A change of a decision or an issue; {@code decisionId} is the row it is about, null for an issue. */
	record DecisionChanged(long postId, long issueId, Long decisionId, DecisionChange change, ChangeActor actor) implements ChangeEvent {
	}

	/** An invitation was made to this address; it reaches the user registered with it, if any. */
	record CircleInvited(long circleId, String email, ChangeActor actor) implements ChangeEvent {
	}

	/** A user joined the circle: by an invitation ({@code direct} false) or added by a member ({@code direct} true). */
	record CircleMemberJoined(long circleId, long userId, boolean direct, ChangeActor actor) implements ChangeEvent {
	}

	/** A post became visible to the members of the circle, for the first time or again after being taken back. */
	record CirclePostShared(long circleId, long postId, ChangeActor actor) implements ChangeEvent {
	}

	/** What a decision change was. */
	enum DecisionChange {
		ISSUE_RAISED, OPINION_ADDED, PENDING_ADDED, APPROVED, REVOKED
	}

}
