import { PostListScope, type PostSummary } from './Post.ts'
import { listOfPosts } from './postApi.ts'
import { type Remote, useRemote } from './useRemote.ts'

/** How many posts the info area shows. The spec allows 1 to 100. */
const RECENT_POST_LIMIT = 7

/** How many posts the list view loads at a time as the reader scrolls (fe/DESIGN.md). */
export const LIST_POST_LIMIT = 20

/** Loads the newest published posts for the info area and the home page. */
export function useListOfRecentPosts(): Remote<PostSummary[]> {
  return useRemote('recent', (signal) => listOfPosts({ limit: RECENT_POST_LIMIT }, signal))
}

/**
 * The posts of the info area: for a signed-in visitor their own newest posts, whatever their status; for anyone else the
 * recent posts the main page already loaded, so no second call is made.
 */
export function useListOfAsidePosts(recent: Remote<PostSummary[]>, signedIn: boolean): Remote<PostSummary[]> {
  const load = (signal: AbortSignal) =>
    signedIn ? listOfPosts({ limit: RECENT_POST_LIMIT, scope: PostListScope.MINE }, signal) : Promise.resolve([])
  const mine = useRemote(`aside-posts:${signedIn}`, load)
  return signedIn ? mine : recent
}
