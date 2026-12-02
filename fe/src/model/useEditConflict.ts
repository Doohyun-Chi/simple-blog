import { useState } from 'react'
import { ConflictChoice } from './useConflictChoice.ts'
import { conflictOfBody, type PostConflict } from './PostConflict.ts'
import { postBody } from './postApi.ts'
import type { usePostDraft } from './usePostDraft.ts'
import type { PostVersionHandle } from './usePostVersion.ts'
import type { SaveState } from './useSavePost.ts'
import { useStaleCheck } from './useStaleCheck.ts'

interface EditConflictOptions {
  saveState: SaveState
  draft: ReturnType<typeof usePostDraft>
  postVersion: PostVersionHandle
  idleMinutes: number
}

/** The latest post a refused save answered, if the last save failed that way. */
function conflictOfSave(saveState: SaveState): PostConflict | null {
  return saveState.status === 'failed' ? (saveState.conflict ?? null) : null
}

/**
 * A post that changed elsewhere since the editor read it, from the two places it shows: the 409 of a save, and the check after
 * the editor sat idle (the notice, then reading the latest post). Either way the writer ends with one of three choices on the
 * latest post, applied together (`apply`): take it, take it but keep what was typed on the clipboard, or save over it by
 * sending the latest version, which is the writer's explicit choice. A save that is refused again opens the dialog again.
 */
export function useEditConflict({ saveState, draft, postVersion, idleMinutes }: EditConflictOptions) {
  const check = useStaleCheck({ slug: draft.exists ? draft.savedSlug : null, version: postVersion, idleMinutes })
  const [fetched, updateFetched] = useState<PostConflict | null>(null)
  const [dismissed, updateDismissed] = useState<PostConflict | null>(null)
  const latest = conflictOfSave(saveState) ?? fetched
  const open = latest !== null && latest !== dismissed
  function settle() {
    updateDismissed(latest)
    check.clear()
  }
  function takeLatest() {
    if (latest !== null) {
      draft.adopt(latest)
      postVersion.adopt(latest.version)
      settle()
    }
  }
  function keepMine() {
    navigator.clipboard.writeText(draft.content).catch((error: unknown) => console.error(error))
    takeLatest()
  }
  async function overwrite() {
    if (latest !== null) {
      postVersion.adopt(latest.version)
      settle()
      await draft.save()
    }
  }
  async function readLatest() {
    try {
      updateFetched(conflictOfBody(await postBody(draft.savedSlug)))
    } catch (error: unknown) {
      console.error(error)
    }
  }
  const actions = { [ConflictChoice.TAKE_LATEST]: takeLatest, [ConflictChoice.KEEP_MINE]: keepMine, [ConflictChoice.OVERWRITE]: overwrite }
  return {
    activity: check.typed,
    latest: open ? latest : null,
    stale: check.stale !== null && !open ? check.stale : null,
    readLatest,
    apply: (choice: ConflictChoice) => actions[choice](),
    /** 닫기: leaves the post as it is; the notice (idle) or the next save brings the choice back. */
    close: () => updateDismissed(latest),
  }
}
