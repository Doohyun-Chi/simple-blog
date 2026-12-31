import { useState } from 'react'
import { PostStatus } from './Post.ts'

/** The circle side of a saved post: its id, and the status the backend stores (private while it is listed in a circle). */
export interface CircleLink {
  postId: number
  status: PostStatus
  /** The slug of the post's only circle; absent unless the post is linked to exactly one circle. */
  circleSlug?: string
}

/** What the editor shows of the circle side: the saved post's id and status, and the circles it starts from. */
export interface CircleLinkState {
  postId: number | null
  status: PostStatus | null
  /** The circle the post is linked to, when it is linked to exactly one; null for none or for several. */
  linkedSlug: string | null
  /** The circle a new post starts in: the one of the page the writer came from, if any. */
  defaultSlug: string | null
  /** Takes the id and stored status from a save's answer, so a first save makes the post a saved one at once. */
  adopt: (saved: { id: number; status: PostStatus }) => void
}

/**
 * The circle state of the post the editor writes. A new post has none until its first save answers with the id; the circle of a
 * saved post is the one it was created in (see usePostDraft, which owns the circle the editor shows).
 */
export function useCircleLink(initial: CircleLink | undefined, defaultSlug: string | null): CircleLinkState {
  const [saved, updateSaved] = useState<CircleLink | null>(initial ?? null)
  return {
    postId: saved?.postId ?? null,
    status: saved?.status ?? null,
    linkedSlug: initial?.circleSlug ?? null,
    defaultSlug,
    adopt: (saved) => updateSaved({ postId: saved.id, status: saved.status }),
  }
}
