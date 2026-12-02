import { useState } from 'react'
import { conflictOfBody, type PostConflict } from './PostConflict.ts'
import { postBody } from './postApi.ts'
import type { usePostDraft } from './usePostDraft.ts'
import type { PostVersionHandle } from './usePostVersion.ts'
import type { SaveState } from './useSavePost.ts'
import { useStaleCheck } from './useStaleCheck.ts'

/** What the editor tells the writer about a post that changed elsewhere, above the editor. */
export type EditNotice = 'stale' | 'undecided'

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

/** The difference view: the markdown of the latest post to compare with, and how often it was asked for. */
function useDiffRequest() {
  const [diff, updateDiff] = useState({ markdown: '', requests: 0 })
  return {
    ...diff,
    show: (markdown: string) => updateDiff((current) => ({ markdown, requests: current.requests + 1 })),
    clear: () => updateDiff({ markdown: '', requests: 0 }),
  }
}

/**
 * A post that changed elsewhere since the editor read it, from the two places it shows: the 409 of a save, and the check after
 * the editor sat idle (the notice, then reading the latest post). Either way the writer ends with one of three choices on the
 * latest post: take it (`takeLatest`), take it but keep what was typed on the clipboard (`keepMine`), or save over it
 * (`overwrite`, by sending the latest version). `showDiff` puts the editor in its diff mode against the latest body first.
 */
export function useEditConflict({ saveState, draft, postVersion, idleMinutes }: EditConflictOptions) {
  const check = useStaleCheck({ slug: draft.exists ? draft.savedSlug : null, version: postVersion, idleMinutes })
  const [fetched, updateFetched] = useState<PostConflict | null>(null)
  const [dismissed, updateDismissed] = useState<PostConflict | null>(null)
  const [undecided, updateUndecided] = useState(false)
  const diff = useDiffRequest()
  const latest = conflictOfSave(saveState) ?? fetched
  const open = latest !== null && latest !== dismissed && !undecided
  function settle() {
    updateDismissed(latest)
    updateUndecided(false)
    check.clear()
    diff.clear()
  }
  function takeLatest() {
    if (latest !== null) {
      draft.adopt(latest)
      postVersion.adopt(latest.version)
      settle()
    }
  }
  async function readLatest() {
    try {
      updateFetched(conflictOfBody(await postBody(draft.savedSlug)))
      updateUndecided(false)
    } catch (error: unknown) {
      console.error(error)
    }
  }
  const notice: EditNotice | null = undecided && latest !== null ? 'undecided' : check.stale !== null && !open ? 'stale' : null
  return {
    activity: check.typed,
    latest: open ? latest : null,
    stale: check.stale,
    notice,
    diffMarkdown: diff.markdown,
    diffRequests: diff.requests,
    readLatest,
    reopen: () => updateUndecided(false),
    later: () => updateUndecided(true),
    showDiff: () => {
      if (latest !== null) {
        diff.show(latest.content)
        updateUndecided(true)
      }
    },
    takeLatest,
    keepMine: () => {
      navigator.clipboard.writeText(draft.content).catch((error: unknown) => console.error(error))
      takeLatest()
    },
    overwrite: async (confirmed: () => Promise<boolean>) => {
      if (latest !== null && await confirmed()) {
        postVersion.adopt(latest.version)
        settle()
        await draft.save()
      }
    },
  }
}
