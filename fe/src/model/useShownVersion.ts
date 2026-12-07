import { useRef, useState } from 'react'
import type { PostHistoryVersion } from './PostHistory.ts'
import { postHistoryVersion } from './postHistoryApi.ts'

/**
 * The past version of a post the reader shows instead of the post: none until one is picked from the history. A version that
 * cannot be read is `failed` until the next one is picked, and the one shown stays. Of picks that follow each other fast the
 * last one wins, whichever answer comes first.
 */
export function useShownVersion(slug: string) {
  const [shown, updateShown] = useState<PostHistoryVersion | null>(null)
  const [failed, updateFailed] = useState(false)
  const latest = useRef(0)
  async function show(version: number) {
    const pick = ++latest.current
    try {
      const past = await postHistoryVersion(slug, version)
      if (pick === latest.current) {
        updateShown(past)
        updateFailed(false)
      }
    } catch (error: unknown) {
      console.error(error)
      updateFailed(pick === latest.current)
    }
  }
  return { shown, failed, show, back: () => updateShown(null) }
}
