import { useEffect, useState } from 'react'
import type { SessionState } from './Identity.ts'
import { createBookmark } from './bookmarkApi.ts'
import { ensureLiked } from './likeSwitch.ts'
import { forgetPendingAction, type PendingAction, PendingKind, takePendingAction } from './pendingAction.ts'
import { postBody } from './postApi.ts'
import { announceBookmarkChange } from './useBookmarks.ts'

/** The pages where a signed-in visitor finishes something else first; the user setting is where a first sign-in completes. */
const USER_SETTING_PATH = '/user'

/** How each kind of pressed action is done again: the like, or the bookmark unless the post is bookmarked already. */
const REDO: Record<PendingKind, (slug: string) => Promise<void>> = {
  [PendingKind.LIKE]: ensureLiked,
  [PendingKind.BOOKMARK]: async (slug) => {
    if ((await postBody(slug)).bookmarkId === null) {
      await createBookmark(slug)
      announceBookmarkChange()
    }
  },
}

async function redo(action: PendingAction): Promise<boolean> {
  try {
    await REDO[action.kind](action.slug)
    return true
  } catch (error: unknown) {
    console.error(error)
    return false
  }
}

/**
 * Does again the like or the bookmark a visitor pressed before signing in, once, when they are signed in; a failed or refused sign-in
 * forgets it, and so does the user setting page: that is where it waits for the first sign-in to be completed, per fe/DESIGN.md.
 * Answers how many times it was done, which the page uses to load what it shows again.
 */
export function useReplayPending(session: SessionState): number {
  const [replays, updateReplays] = useState(0)
  const refused = session.status === 'anonymous' && session.failure !== null
  const signedIn = session.status === 'signedIn'
  useEffect(() => {
    if (refused) {
      forgetPendingAction()
    }
    if (!signedIn || window.location.pathname === USER_SETTING_PATH) {
      return
    }
    const action = takePendingAction()
    if (action !== null) {
      void redo(action).then((done) => done && updateReplays((count) => count + 1))
    }
  }, [refused, signedIn])
  return replays
}
