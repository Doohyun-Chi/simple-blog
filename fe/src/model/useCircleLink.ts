import { useState } from 'react'
import { PostStatus } from './Post.ts'

/** The circle side of a saved post: its id, and the status the backend stores (private while it is listed in a circle). */
export interface CircleLink {
  postId: number
  status: PostStatus
}

/** The words a linked post's status control shows: its status changes only once it is unlinked from every circle. */
export const LINKED_STATUS_TEXT = '써클에 연결된 글은 상태를 바꿀 수 없습니다. 먼저 연결을 해제하세요.'

/**
 * The circle state of the post the editor writes. A new post has none until it is saved; a post listed in a circle is linked, and it
 * stays linked until the circle list is changed. Publishing it to a circle makes it private (markPrivate).
 */
export function useCircleLink(initial: CircleLink | undefined) {
  const [status, updateStatus] = useState<PostStatus | null>(initial?.status ?? null)
  return {
    postId: initial?.postId ?? null,
    status,
    linked: status === PostStatus.PRIVATE,
    markPrivate: () => updateStatus(PostStatus.PRIVATE),
  }
}
