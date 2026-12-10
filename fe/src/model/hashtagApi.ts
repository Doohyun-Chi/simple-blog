import { requestJson } from './apiClient.ts'
import type { Hashtag, HashtagList } from './Hashtag.ts'

const HASHTAGS_PATH = '/public/api/v1/hashtags'

/** Calls `GET /public/api/v1/hashtags` (operationId: listOfHashtags) without a limit, so the server's default: the tags the most posts carry. */
export async function listOfHashtags(signal?: AbortSignal): Promise<Hashtag[]> {
  return (await requestJson<HashtagList>(HASHTAGS_PATH, { signal })).hashtags
}
