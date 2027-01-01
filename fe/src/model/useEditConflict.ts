import { useMemo, useState } from 'react'
import { mergedIntegrations } from './integration.ts'
import { hashTagsText } from './Post.ts'
import { ConflictChoice } from './useConflictChoice.ts'
import { conflictOfBody, type PostConflict } from './PostConflict.ts'
import { postBody } from './postApi.ts'
import { mergePost, type MergeSides, type PostBase, resolvedPost } from './postMerge.ts'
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

/** The title, body and tags of a post, which is what a merge works on. */
export function baseOf({ title, content, hashTags }: PostBase): PostBase {
  return { title, content, hashTags }
}

/** The writer's text merged with the latest post over the base the editor read, once there is a base to merge over. */
export function useMerge(latest: PostConflict | null, base: PostBase | null, mine: PostBase) {
  const { title, content, hashTags } = mine
  return useMemo(
    () => (latest === null || base === null ? null : mergePost({ title, content, hashTags }, base, baseOf(latest))),
    [latest, base, title, content, hashTags],
  )
}

/**
 * A post that changed elsewhere since the editor read it, from the two places it shows: the 409 of a save, and the check after
 * the editor sat idle (the notice, then reading the latest post). Either way the writer ends with one of four choices on the
 * latest post, applied together (`apply`): merge it with what was typed (when the base is known), take it, take it but keep what
 * was typed on the clipboard, or save over it by sending the latest version, which is the writer's explicit choice. A merge only
 * fills the editor; the writer reviews it and saves, and a save that is refused again opens the dialog again.
 */
export function useEditConflict({ saveState, draft, postVersion, idleMinutes }: EditConflictOptions) {
  const check = useStaleCheck({ slug: draft.exists ? draft.savedSlug : null, version: postVersion, idleMinutes })
  const [fetched, updateFetched] = useState<PostConflict | null>(null)
  const [dismissed, updateDismissed] = useState<PostConflict | null>(null)
  const latest = conflictOfSave(saveState) ?? fetched
  const open = latest !== null && latest !== dismissed
  const mine = { title: draft.title, content: draft.content, hashTags: hashTagsText(draft.typedTags) }
  const merge = useMerge(open ? latest : null, postVersion.base(), mine)
  /**
   * Takes the latest post into the editor. The integrations follow the writer's change where the latest post did not change them
   * (mergedIntegrations), or are the latest post's outright when `takeLatest` is set.
   */
  function adoptLatest(shown?: PostBase, takeLatest = false) {
    if (latest !== null) {
      const server = latest.integrations ?? draft.savedIntegrations
      const connected = takeLatest ? server : mergedIntegrations(draft.connected, draft.savedIntegrations, server)
      draft.adopt(baseOf(latest), shown, { server, connected })
      postVersion.adopt(latest.version, baseOf(latest))
      updateDismissed(latest)
      check.clear()
    }
  }
  function keepMine() {
    navigator.clipboard.writeText(draft.content).catch((error: unknown) => console.error(error))
    adoptLatest()
  }
  async function overwrite() {
    if (latest !== null) {
      postVersion.adopt(latest.version, baseOf(latest))
      updateDismissed(latest)
      check.clear()
      await draft.saveOver(latest.integrations ?? draft.savedIntegrations)
    }
  }
  async function readLatest() {
    try {
      updateFetched(conflictOfBody(await postBody(draft.savedSlug)))
    } catch (error: unknown) {
      console.error(error)
    }
  }
  const actions = {
    [ConflictChoice.MERGE]: (sides: MergeSides) => adoptLatest(merge === null ? undefined : resolvedPost(merge, sides)),
    [ConflictChoice.TAKE_LATEST]: () => adoptLatest(undefined, true),
    [ConflictChoice.KEEP_MINE]: keepMine,
    [ConflictChoice.OVERWRITE]: overwrite,
  }
  return {
    activity: check.typed,
    latest: open ? latest : null,
    merge,
    stale: check.stale !== null && !open ? check.stale : null,
    readLatest,
    apply: (choice: ConflictChoice, sides: MergeSides) => actions[choice](sides),
    /** 닫기: leaves the post as it is; the notice (idle) or the next save brings the choice back. */
    close: () => updateDismissed(latest),
  }
}
