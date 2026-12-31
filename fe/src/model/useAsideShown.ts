import { useState } from 'react'
import { useDraft, useSelectedThread, useSelectionPicks } from './commentStore.ts'
import { useMatchesMedia } from './useMatchesMedia.ts'

const ASIDE_STORAGE_KEY = 'right-aside-view'
const SHOWN = 'shown'
const HIDDEN = 'hidden'

/** Below this width the info area sits under the reading area, so it always shows and has no buttons. */
export const NARROW_MEDIA = '(max-width: 45em)'

/** The choice the reader saved; shown by default, and when nothing is kept or the storage cannot be read. */
function storedShown(): boolean {
  try {
    return window.localStorage.getItem(ASIDE_STORAGE_KEY) !== HIDDEN
  } catch {
    return true
  }
}

function keepShown(shown: boolean) {
  try {
    window.localStorage.setItem(ASIDE_STORAGE_KEY, shown ? SHOWN : HIDDEN)
  } catch {
    // The choice just is not kept.
  }
}

/** The comment being written or the thread picked, as one key: a change of it is a new thing to show. */
function selectionKeyOf(draftId: number | undefined, threadId: number | null): string | null {
  if (draftId !== undefined) {
    return `draft:${draftId}`
  }
  return threadId === null ? null : `thread:${threadId}`
}

/**
 * Whether the info area is shown. The saved choice decides; each pick of a comment or thread shows it for as long as the selection
 * lasts, and closing the selection hides it again. Once shown, it stays mounted so its drafts and its ad survive hiding.
 */
export function useAsideShown() {
  const narrow = useMatchesMedia(NARROW_MEDIA)
  const draft = useDraft()
  const threadId = useSelectedThread()
  const picks = useSelectionPicks()
  const key = selectionKeyOf(draft?.id, threadId)
  const [saved, updateSaved] = useState(storedShown)
  const [revealed, updateRevealed] = useState(false)
  const [seenKey, updateSeenKey] = useState(key)
  const [seenPicks, updateSeenPicks] = useState(picks)
  if (key !== seenKey) {
    updateSeenKey(key)
    updateRevealed(key !== null)
  }
  if (picks !== seenPicks) {
    // Every pick shows the area, even of the thread already selected, which changes no key.
    updateSeenPicks(picks)
    updateRevealed(true)
  }
  const shown = narrow || saved || revealed
  const [everShown, updateEverShown] = useState(shown)
  if (shown && !everShown) {
    updateEverShown(true)
  }
  return {
    shown,
    mounted: everShown || shown,
    narrow,
    hide: () => {
      keepShown(false)
      updateSaved(false)
      updateRevealed(false)
    },
    show: () => {
      keepShown(true)
      updateSaved(true)
      updateRevealed(false)
    },
  }
}
