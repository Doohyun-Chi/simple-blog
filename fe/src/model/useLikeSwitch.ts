import { useState } from 'react'
import { postLike } from './likeApi.ts'
import { switchLike } from './likeSwitch.ts'
import { PendingKind, signInThenRedo } from './pendingAction.ts'
import { useSignedIn } from './SignedIn.ts'

/** What a listed post says about its likes; `liked` is null where the list cannot say whether the visitor likes it (the highlights). */
export interface ListedLike {
  count: number
  liked: boolean | null
}

/**
 * The likes of a post in a list and the press of its heart: a visitor who is not signed in is sent to sign in and the like is done
 * when they come back; a signed-in one likes the post or cancels the like, and the count follows once the request is applied.
 */
export function useLikeSwitch(slug: string, initial: ListedLike) {
  const [like, updateLike] = useState(initial)
  const [busy, updateBusy] = useState(false)
  const signedIn = useSignedIn()
  const press = async () => {
    if (!signedIn) {
      signInThenRedo({ kind: PendingKind.LIKE, slug })
      return
    }
    updateBusy(true)
    try {
      const applied = await switchLike(slug, like.liked ?? (await postLike(slug)).liked)
      if (applied !== null) {
        updateLike({ count: applied.count, liked: like.liked === null ? null : applied.liked })
      }
    } catch (error: unknown) {
      console.error(error)
    } finally {
      updateBusy(false)
    }
  }
  return { like, busy, press }
}
