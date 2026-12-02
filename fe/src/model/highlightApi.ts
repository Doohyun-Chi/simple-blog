import { requestJson } from './apiClient.ts'
import { HIGHLIGHT_LIMIT, type HighlightList, type PostHighlight } from './Highlight.ts'

const HIGHLIGHTS_PATH = '/public/api/v1/highlights'

/** Calls `GET /public/api/v1/highlights` (operationId: listOfHighlights) with the largest limit: the posts readers like most. */
export async function listOfHighlights(signal?: AbortSignal): Promise<PostHighlight[]> {
  return (await requestJson<HighlightList>(`${HIGHLIGHTS_PATH}?limit=${HIGHLIGHT_LIMIT}`, { signal })).posts
}
