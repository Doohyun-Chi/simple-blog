import { useCallback, useEffect, useState } from 'react'
import { hashTagsText } from './Post.ts'
import { conflictOfVersion, type PostHistoryEntry, versionLabelOf } from './PostHistory.ts'
import { postHistory, postHistoryVersion } from './postHistoryApi.ts'
import type { PostConflict } from './PostConflict.ts'
import { type MergeSides, type PostBase, resolvedPost } from './postMerge.ts'
import { ConflictChoice } from './useConflictChoice.ts'
import { baseOf, useMerge } from './useEditConflict.ts'
import type { usePostDraft } from './usePostDraft.ts'
import type { PostVersionHandle } from './usePostVersion.ts'

interface HistoryCompareOptions {
  /** The slug the post is saved under, which its history is read with. */
  slug: string
  draft: ReturnType<typeof usePostDraft>
  postVersion: PostVersionHandle
}

/** A version of the combo box: the number it stands for and how it is written. */
export interface VersionOption {
  version: number
  label: string
}

/** The saved versions of the post, read when the editor opens and again on `reload`; the list read before stays until the new one comes. */
function useHistoryEntries(slug: string) {
  const [entries, updateEntries] = useState<PostHistoryEntry[]>([])
  const reload = useCallback(() => {
    postHistory(slug)
      .then((history) => updateEntries(history.versions))
      .catch((error: unknown) => console.error(error))
  }, [slug])
  useEffect(reload, [reload])
  return { entries, reload }
}

/** The version the editor holds, always first, then the others the history has, the highest first. */
function optionsOf(current: number, entries: PostHistoryEntry[]): VersionOption[] {
  const others = entries.filter((entry) => entry.version !== current).map((entry) => ({ version: entry.version, label: versionLabelOf(entry) }))
  return [{ version: current, label: `v${current} (현재)` }, ...others]
}

/**
 * Comparing the text of the editor with a past version of the post, in the dialog of a conflict (ConflictMode.HISTORY): the
 * version picked is read when 비교 is pressed and takes the place of the latest post. What is chosen in the dialog only fills the
 * editor, and the editor keeps the version it has: the past version is never adopted, so the next save is not refused as a conflict
 * and what the editor holds then is saved on top of the version it has, as the newest. There is no overwriting to choose.
 */
export function useHistoryCompare({ slug, draft, postVersion }: HistoryCompareOptions) {
  const { entries, reload } = useHistoryEntries(slug)
  const [chosen, updateChosen] = useState<number | null>(null)
  const [past, updatePast] = useState<PostConflict | null>(null)
  const current = postVersion.current()
  const picked = chosen ?? current
  const merge = useMerge(past, postVersion.base(), { title: draft.title, content: draft.content, hashTags: hashTagsText(draft.typedTags) })
  async function open() {
    try {
      updatePast(conflictOfVersion(await postHistoryVersion(slug, picked)))
    } catch (error: unknown) {
      console.error(error)
    }
  }
  /** Puts `shown` (the past version when not given) in the editor, which still counts what it read as saved, so it is unsaved. */
  function fill(shown?: PostBase) {
    const saved = postVersion.base()
    if (past !== null && saved !== null) {
      draft.adopt(saved, shown ?? baseOf(past))
    }
    updatePast(null)
  }
  function keepMine() {
    navigator.clipboard.writeText(draft.content).catch((error: unknown) => console.error(error))
    fill()
  }
  const actions: Record<ConflictChoice, (sides: MergeSides) => void> = {
    [ConflictChoice.MERGE]: (sides) => fill(merge === null ? undefined : resolvedPost(merge, sides)),
    [ConflictChoice.TAKE_LATEST]: () => fill(),
    [ConflictChoice.KEEP_MINE]: keepMine,
    /** The dialog does not offer it: the editor's text is saved on top of its own version by saving. */
    [ConflictChoice.OVERWRITE]: () => updatePast(null),
  }
  return {
    options: optionsOf(current, entries),
    picked,
    canCompare: picked !== current,
    past,
    merge,
    reload,
    open,
    pick: (version: number) => updateChosen(version === current ? null : version),
    apply: (choice: ConflictChoice, sides: MergeSides) => actions[choice](sides),
    close: () => updatePast(null),
  }
}
