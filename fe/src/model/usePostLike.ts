import { useEffect, useState } from 'react'
import { postLike } from './likeApi.ts'
import { switchLike } from './likeSwitch.ts'
import { PendingKind, signInThenRedo } from './pendingAction.ts'
import type { PostLike } from './PostLike.ts'
import { useSignedIn } from './SignedIn.ts'

/** Where the last press stands: none or done, being applied, not applied within the polls, or refused. */
export const LikeProgress = { IDLE: 'idle', BUSY: 'busy', PENDING: 'pending', FAILED: 'failed' } as const
export type LikeProgress = (typeof LikeProgress)[keyof typeof LikeProgress]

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
  const signedIn = useSignedIn()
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
    if (!signedIn) {
      signInThenRedo({ kind: PendingKind.LIKE, slug })
      return
    }
    if (like === null) {
      return
    }
    updateProgress(LikeProgress.BUSY)
    try {
      const applied = await switchLike(slug, like.liked)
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
