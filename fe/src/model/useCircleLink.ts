import { useState } from 'react'
import { PostStatus } from './Post.ts'

/** The circle side of a saved post: its id, and the status the backend stores (private while it is listed in a circle). */
export interface CircleLink {
  postId: number
  status: PostStatus
}

/** The words a linked post's status control shows: its status changes only once it is unlinked from every circle. */
export const LINKED_STATUS_TEXT = '써클에 연결된 글은 상태를 바꿀 수 없습니다. 먼저 연결을 해제하세요.'

/** What the editor shows of the circle side: the saved post's id and status, and what changes them. */
export interface CircleLinkState {
  postId: number | null
  status: PostStatus | null
  linked: boolean
  /** The circle the publish control starts on: the selected circle of the page the writer came from, if any. */
  defaultSlug: string | null
  /** Takes the id and stored status from a save's answer, so a first save makes the post publishable to a circle at once. */
  adopt: (saved: { id: number; status: PostStatus }) => void
  markPrivate: () => void
}

/**
 * The circle state of the post the editor writes. A new post has none until its first save answers with the id; a post listed in
 * a circle is linked, and it stays linked until the circle list is changed. Publishing it to a circle makes it private (markPrivate).
 */
export function useCircleLink(initial: CircleLink | undefined, defaultSlug: string | null): CircleLinkState {
  const [saved, updateSaved] = useState<CircleLink | null>(initial ?? null)
  return {
    postId: saved?.postId ?? null,
    status: saved?.status ?? null,
    linked: saved?.status === PostStatus.PRIVATE,
    defaultSlug,
    adopt: (saved) => updateSaved({ postId: saved.id, status: saved.status }),
    markPrivate: () => updateSaved((current) => (current === null ? null : { ...current, status: PostStatus.PRIVATE })),
  }
}
