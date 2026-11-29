import { useEffect, useState } from 'react'
import { likePost, postLike, unlikePost } from './likeApi.ts'
import { LIKE_POLL_ATTEMPTS, LIKE_POLL_INTERVAL_MILLIS, type PostLike } from './PostLike.ts'

/** Where the last press stands: none or done, being applied, not applied within the polls, or refused. */
export const LikeProgress = { IDLE: 'idle', BUSY: 'busy', PENDING: 'pending', FAILED: 'failed' } as const
export type LikeProgress = (typeof LikeProgress)[keyof typeof LikeProgress]

function delay(millis: number): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, millis))
}

/** The likes once the request with the key is applied, checked LIKE_POLL_ATTEMPTS times; null when it is not by then. */
async function appliedLike(slug: string, issuedKey: string): Promise<PostLike | null> {
  for (let attempt = 0; attempt < LIKE_POLL_ATTEMPTS; attempt++) {
    await delay(LIKE_POLL_INTERVAL_MILLIS)
    const like = await postLike(slug, issuedKey)
    if (like.applied === true) {
      return like
    }
  }
  return null
}

/** The likes of a post and its switch, shared by the like boxes of the page. */
export type PostLikeControl = ReturnType<typeof usePostLike>

/**
 * The likes of a post and the switch that likes it or cancels the like. A press is queued by the backend, so the new count
 * shows once the request is applied; when it is not within the polls, the progress is pending and the count stays. Nothing
 * is loaded unless `enabled`, for a post that cannot be liked.
 */
export function usePostLike(slug: string, enabled: boolean) {
  const [like, updateLike] = useState<PostLike | null>(null)
  const [progress, updateProgress] = useState<LikeProgress>(LikeProgress.IDLE)
  useEffect(() => {
    if (!enabled) {
      return
    }
    const controller = new AbortController()
    postLike(slug, undefined, controller.signal).then(updateLike).catch((error: unknown) => {
      if (!controller.signal.aborted) {
        console.error(error)
      }
    })
    return () => controller.abort()
  }, [slug, enabled])
  const toggle = async () => {
    if (like === null) {
      return
    }
    updateProgress(LikeProgress.BUSY)
    try {
      const { issuedKey } = await (like.liked ? unlikePost(slug) : likePost(slug))
      const applied = await appliedLike(slug, issuedKey)
      if (applied !== null) {
        updateLike(applied)
      }
      updateProgress(applied === null ? LikeProgress.PENDING : LikeProgress.IDLE)
    } catch (error: unknown) {
      console.error(error)
      updateProgress(LikeProgress.FAILED)
    }
  }
  return { like, progress, toggle }
}
