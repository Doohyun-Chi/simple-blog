/** Who wrote a comment, as be/apispec.yaml gives it: the signed-in user, or an agent acting with a user's key. */
export const AuthorKind = { USER: 'USER', AGENT: 'AGENT' } as const
export type AuthorKind = (typeof AuthorKind)[keyof typeof AuthorKind]

/** One comment of a post (be/apispec.yaml, Comment). A root carries its anchor; a reply carries its root's id and resolved state. */
export interface Comment {
  id: number
  parentId: number | null
  /** The comment link of a root made on a text of the body; null for a reply and for a comment on the whole post. */
  anchorUrl: string | null
  /** The text the root was made on; null for a reply. */
  anchorText: string | null
  authorKind: AuthorKind
  /** The nick name of the writer; null when none is set. */
  author: string | null
  comment: string
  resolved: boolean
  /** Whether the requester wrote the comment. */
  mine: boolean
  createdDate: string
}

/** A root comment with its replies, oldest first. */
export interface CommentThread {
  comment: Comment
  replies: Comment[]
}

export interface CommentThreadList {
  threads: CommentThread[]
}

/** The answer to a new root comment: the comment, and the version of the post, which a comment does not change. */
export interface CommentCreation {
  comment: Comment
  version: number
}

/** Where a comment link leads: the post's slug and the id of the thread's root comment (be/apispec.yaml, CommentLocation). */
export interface CommentLocation {
  postSlug: string
  threadId: number
}
