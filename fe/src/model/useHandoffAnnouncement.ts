import { useCallback, useRef } from 'react'

/**
 * The announcement of the reader's issues that left the answer section. `show` displays it and resolves when it closes; while one is
 * open, the next one is not shown, so the reader sees one at a time from this screen.
 */
export function useHandoffAnnouncement(show: () => Promise<void>): () => void {
  const handoffOpen = useRef(false)
  return useCallback(() => {
    if (handoffOpen.current) {
      return
    }
    handoffOpen.current = true
    void show().then(() => {
      handoffOpen.current = false
    })
  }, [show])
}
