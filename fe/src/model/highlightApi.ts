import { requestJson } from './apiClient.ts'
import type { HighlightList, PostHighlight } from './Highlight.ts'

const HIGHLIGHTS_PATH = '/public/api/v1/highlights'

/**
 * Calls `GET /public/api/v1/highlights` (operationId: listOfHighlights) without a limit, so the server's default (all it holds):
 * the posts readers like most.
 */
export async function listOfHighlights(signal?: AbortSignal): Promise<PostHighlight[]> {
  return (await requestJson<HighlightList>(HIGHLIGHTS_PATH, { signal })).posts
}
