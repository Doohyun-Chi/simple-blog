import { listOfPosts } from './postApi.ts'
import type { PostSummary } from './Post.ts'
import { type Remote, useRemote } from './useRemote.ts'
import { useSettledValue } from './useSettledValue.ts'

/** How many posts the link dialog offers at once. */
const LINKABLE_POSTS_LIMIT = 10

/** How long typing must pause before the posts are searched. */
const SEARCH_DELAY_MILLIS = 300

/**
 * The posts a link can point to: those whose title or content holds the typed words, or the newest ones while nothing
 * is typed. The search waits for typing to pause.
 */
export function useLinkablePosts(typed: string): Remote<PostSummary[]> {
  const query = useSettledValue(typed.trim(), SEARCH_DELAY_MILLIS)
  return useRemote(query, (signal) => listOfPosts(query === '' ? { limit: LINKABLE_POSTS_LIMIT } : { query, limit: LINKABLE_POSTS_LIMIT }, signal))
}
