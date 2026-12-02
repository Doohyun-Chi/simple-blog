import type { PostHighlight } from './Highlight.ts'
import { listOfHighlights } from './highlightApi.ts'
import { type Remote, useRemote } from './useRemote.ts'

/** The highlights of the front page, loaded once while the front page is open. */
export function useHighlights(): Remote<PostHighlight[]> {
  return useRemote('highlights', (signal) => listOfHighlights(signal))
}
