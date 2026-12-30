import { useEffect } from 'react'
import { selectThread, setReadingVersion, startReading, stopReading } from './commentStore.ts'

/** The thread named by `?comment={threadId}`, which a comment link opens; null when the address names none. */
function threadIdOf(search: string): number | null {
  const value = new URLSearchParams(search).get('comment')
  return value !== null && /^\d+$/.test(value) ? Number(value) : null
}

/**
 * Starts the reading of a post with comments for a signed-in visitor and selects the thread the address names, if any. The version
 * is kept apart from the start: a saved comment must not restart the reading, which would clear the selection.
 */
export function useCommentReading(slug: string, version: number, canResolve: boolean, enabled: boolean) {
  useEffect(() => {
    if (!enabled) {
      return
    }
    startReading(slug, canResolve)
    selectThread(threadIdOf(window.location.search))
    return () => stopReading()
  }, [slug, canResolve, enabled])
  useEffect(() => {
    if (enabled) {
      setReadingVersion(version)
    }
  }, [version, enabled])
}
