import { type PostHighlight, highlightOfSummary } from './Highlight.ts'
import { listOfCircleHighlights } from './circlePostApi.ts'
import { type Remote, useRemote } from './useRemote.ts'

/** The most liked posts of a circle, loaded while its main page is open; they are not cached, as they differ per member. */
export function useCircleHighlights(slug: string): Remote<PostHighlight[]> {
  return useRemote(`circle-highlights:${slug}`, async (signal) => (await listOfCircleHighlights(slug, signal)).map(highlightOfSummary))
}
