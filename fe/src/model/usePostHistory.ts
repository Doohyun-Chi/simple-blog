import type { PostHistory } from './PostHistory.ts'
import { postHistory } from './postHistoryApi.ts'
import { type Remote, useRemote } from './useRemote.ts'

/** Loads the saved versions of the post with this slug, again each time the slug changes. */
export function usePostHistory(slug: string): Remote<PostHistory> {
  return useRemote(slug, (signal) => postHistory(slug, signal))
}
